package com.example.utils

import com.example.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object FinancialCalculators {

    fun calculateSip(
        monthlyInvestment: Double,
        annualReturnRate: Double,
        tenureYears: Int
    ): SipResult {
        val n = tenureYears * 12
        val i = (annualReturnRate / 100.0) / 12.0
        val invested = monthlyInvestment * n

        val totalValue = if (i > 0) {
            monthlyInvestment * (( (1.0 + i).pow(n.toDouble()) - 1.0 ) / i) * (1.0 + i)
        } else {
            invested
        }
        val returns = max(0.0, totalValue - invested)

        return SipResult(
            investedAmount = invested,
            estReturns = returns,
            totalValue = totalValue
        )
    }

    fun calculateStepUpSip(
        initialMonthly: Double,
        annualStepUpPercent: Double,
        annualReturnRate: Double,
        tenureYears: Int
    ): StepUpSipResult {
        val monthlyRate = (annualReturnRate / 100.0) / 12.0
        var totalInvested = 0.0
        var corpus = 0.0
        var currentMonthly = initialMonthly

        for (year in 1..tenureYears) {
            for (month in 1..12) {
                totalInvested += currentMonthly
                corpus = (corpus + currentMonthly) * (1.0 + monthlyRate)
            }
            if (year < tenureYears) {
                currentMonthly *= (1.0 + annualStepUpPercent / 100.0)
            }
        }

        val returns = max(0.0, corpus - totalInvested)
        return StepUpSipResult(
            totalInvested = totalInvested,
            estReturns = returns,
            maturityValue = corpus,
            finalMonthlySip = currentMonthly
        )
    }

    fun calculateIncomeTax(
        grossSalary: Double,
        otherIncome: Double = 0.0,
        deduction80C: Double = 0.0,
        deduction80D: Double = 0.0,
        hraExemption: Double = 0.0,
        npsDeduction: Double = 0.0
    ): IncomeTaxResult {
        val totalGross = grossSalary + otherIncome

        // New Tax Regime (FY 2024-25 / 2025-26 Budget with ₹75,000 std deduction)
        val newStdDeduction = 75_000.0
        val newTaxable = max(0.0, totalGross - newStdDeduction)
        var newTax = 0.0

        if (newTaxable > 300_000.0) {
            val slab1 = min(newTaxable, 700_000.0) - 300_000.0
            newTax += slab1 * 0.05
        }
        if (newTaxable > 700_000.0) {
            val slab2 = min(newTaxable, 1_000_000.0) - 700_000.0
            newTax += slab2 * 0.10
        }
        if (newTaxable > 1_000_000.0) {
            val slab3 = min(newTaxable, 1_200_000.0) - 1_000_000.0
            newTax += slab3 * 0.15
        }
        if (newTaxable > 1_200_000.0) {
            val slab4 = min(newTaxable, 1_500_000.0) - 1_200_000.0
            newTax += slab4 * 0.20
        }
        if (newTaxable > 1_500_000.0) {
            val slab5 = newTaxable - 1_500_000.0
            newTax += slab5 * 0.30
        }

        // Rebate u/s 87A: If taxable income <= 7,00,000, tax is zero in New Regime
        if (newTaxable <= 700_000.0) {
            newTax = 0.0
        }
        val finalNewTax = newTax * 1.04 // 4% Health & Education cess

        // Old Tax Regime
        val oldStdDeduction = 50_000.0
        val totalDeductions = min(150_000.0, deduction80C) +
                min(50_000.0, deduction80D) +
                hraExemption +
                min(50_000.0, npsDeduction) +
                oldStdDeduction

        val oldTaxable = max(0.0, totalGross - totalDeductions)
        var oldTax = 0.0

        if (oldTaxable > 250_000.0) {
            val s1 = min(oldTaxable, 500_000.0) - 250_000.0
            oldTax += s1 * 0.05
        }
        if (oldTaxable > 500_000.0) {
            val s2 = min(oldTaxable, 1_000_000.0) - 500_000.0
            oldTax += s2 * 0.20
        }
        if (oldTaxable > 1_000_000.0) {
            val s3 = oldTaxable - 1_000_000.0
            oldTax += s3 * 0.30
        }

        // Old regime rebate up to 5L
        if (oldTaxable <= 500_000.0) {
            oldTax = 0.0
        }
        val finalOldTax = oldTax * 1.04

        val (rec, diff) = if (finalNewTax <= finalOldTax) {
            "New Tax Regime (Saves ₹${(finalOldTax - finalNewTax).roundToInt()})" to (finalOldTax - finalNewTax)
        } else {
            "Old Tax Regime (Saves ₹${(finalNewTax - finalOldTax).roundToInt()})" to (finalNewTax - finalOldTax)
        }

        return IncomeTaxResult(
            taxableIncome = newTaxable,
            newRegimeTax = finalNewTax,
            oldRegimeTax = finalOldTax,
            recommendation = rec,
            taxSaved = diff
        )
    }

    // -------------------------------------------------------------
    // NEW: HRA CALCULATOR (Section 10(13A))
    // -------------------------------------------------------------
    fun calculateHra(
        basicSalaryAnnual: Double,
        daAnnual: Double = 0.0,
        hraReceivedAnnual: Double,
        rentPaidAnnual: Double,
        isMetro: Boolean = true
    ): HraResult {
        val salaryForHra = basicSalaryAnnual + daAnnual
        val tenPercentSalary = salaryForHra * 0.10
        val rentMinusTenPercent = max(0.0, rentPaidAnnual - tenPercentSalary)
        val metroPercent = if (isMetro) 0.50 else 0.40
        val percentOfSalary = salaryForHra * metroPercent

        // Exemption is minimum of the three
        val exemptHra = min(hraReceivedAnnual, min(rentMinusTenPercent, percentOfSalary))
        val taxableHra = max(0.0, hraReceivedAnnual - exemptHra)
        val taxSaved = exemptHra * 0.312 // assuming 30% slab + 4% cess

        val condition = when (exemptHra) {
            hraReceivedAnnual -> "Capped by actual HRA received"
            rentMinusTenPercent -> "Capped by rent paid minus 10% of basic"
            else -> if (isMetro) "Capped by 50% of Basic (Metro rule)" else "Capped by 40% of Basic (Non-Metro)"
        }

        return HraResult(
            actualHra = hraReceivedAnnual,
            exemptHra = exemptHra,
            taxableHra = taxableHra,
            approxTaxSaved = taxSaved,
            calculationCondition = condition
        )
    }

    // -------------------------------------------------------------
    // NEW: CAPITAL GAINS TAX (Budget 2024 Rules)
    // -------------------------------------------------------------
    fun calculateCapitalGains(
        assetType: String, // "Equity", "Debt", "Real Estate"
        buyPrice: Double,
        sellPrice: Double,
        holdingPeriodMonths: Int
    ): CapitalGainsResult {
        val totalGain = max(0.0, sellPrice - buyPrice)

        var taxRatePercent = 0.0
        var exemption = 0.0

        when (assetType) {
            "Equity" -> {
                if (holdingPeriodMonths < 12) {
                    // STCG: 20% under Budget 2024
                    taxRatePercent = 20.0
                    exemption = 0.0
                } else {
                    // LTCG: 12.5% with ₹1.25 Lakh exemption under Budget 2024
                    taxRatePercent = 12.5
                    exemption = min(totalGain, 125_000.0)
                }
            }
            "Real Estate" -> {
                if (holdingPeriodMonths < 24) {
                    taxRatePercent = 30.0 // slab rate
                    exemption = 0.0
                } else {
                    // LTCG: 12.5% without indexation
                    taxRatePercent = 12.5
                    exemption = 0.0
                }
            }
            else -> { // Debt
                taxRatePercent = 30.0 // Slab rate
                exemption = 0.0
            }
        }

        val taxableGain = max(0.0, totalGain - exemption)
        val baseTax = taxableGain * (taxRatePercent / 100.0)
        val finalTax = baseTax * 1.04 // 4% cess
        val netInHand = sellPrice - finalTax

        return CapitalGainsResult(
            assetType = assetType,
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            totalGain = totalGain,
            taxRatePercent = taxRatePercent,
            exemptionUsed = exemption,
            taxableGain = taxableGain,
            taxPayable = finalTax,
            netPostTaxInHand = netInHand
        )
    }

    // -------------------------------------------------------------
    // PHASE 2: GOODS & SERVICES TAX (GST) ENGINE (CBIC STATUTORY)
    // -------------------------------------------------------------
    fun calculateGst(
        amount: Double,
        ratePercent: Double,
        isGstInclusive: Boolean,
        isInterState: Boolean = false,
        reverseChargeApplicable: Boolean = false
    ): GstResult {
        return GstEngine.calculateGst(
            amount = amount,
            ratePercent = ratePercent,
            isGstInclusive = isGstInclusive,
            isInterState = isInterState,
            reverseChargeApplicable = reverseChargeApplicable
        )
    }

    // -------------------------------------------------------------
    // PHASE 3: FY 2025–26 STATUTORY CAPITAL GAINS ENGINE
    // -------------------------------------------------------------
    fun calculateCapitalGainsFY2025(
        assetClass: CapitalGainsAssetClass,
        buyPrice: Double,
        sellPrice: Double,
        holdingPeriodMonths: Int,
        transferDateBracket: TransferDateBracket = TransferDateBracket.ON_OR_AFTER_23_JULY_2024,
        fmvAsOn31Jan2018: Double? = null,
        propertyPurchaseYear: String? = null,
        propertySaleYear: String = "2024-25",
        isResidentIndividualOrHuf: Boolean = true,
        applicableSlabRatePercent: Double = 30.0
    ): CapitalGainsFY2025Result {
        return CapitalGainsEngine.calculateCapitalGains(
            assetClass = assetClass,
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            holdingPeriodMonths = holdingPeriodMonths,
            transferDateBracket = transferDateBracket,
            fmvAsOn31Jan2018 = fmvAsOn31Jan2018,
            propertyPurchaseYear = propertyPurchaseYear,
            propertySaleYear = propertySaleYear,
            isResidentIndividualOrHuf = isResidentIndividualOrHuf,
            applicableSlabRatePercent = applicableSlabRatePercent
        )
    }

    fun compareRealEstateGrandfathering(
        buyPrice: Double,
        sellPrice: Double,
        purchaseYear: String = "2015-16",
        saleYear: String = "2024-25",
        isResidentIndividualOrHuf: Boolean = true
    ): RealEstateComparisonResult {
        return CapitalGainsEngine.compareRealEstateGrandfathering(
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            purchaseYear = purchaseYear,
            saleYear = saleYear,
            isResidentIndividualOrHuf = isResidentIndividualOrHuf
        )
    }

    fun calculateCapitalLossSetOff(
        stcgGross: Double,
        ltcgGross: Double,
        stclAvailable: Double,
        ltclAvailable: Double
    ): CapitalGainsLossSetOffResult {
        return CapitalGainsEngine.calculateLossSetOff(
            stcgGross = stcgGross,
            ltcgGross = ltcgGross,
            stclAvailable = stclAvailable,
            ltclAvailable = ltclAvailable
        )
    }

    // -------------------------------------------------------------
    // NEW: CRYPTO TAX CALCULATOR (Section 115BBH)
    // -------------------------------------------------------------
    fun calculateCryptoTax(
        buyCost: Double,
        sellValue: Double
    ): CryptoTaxResult {
        val profit = max(0.0, sellValue - buyCost)
        val flatTax30 = profit * 0.30
        val cess4 = flatTax30 * 0.04
        val totalTax = flatTax30 + cess4
        val tds1 = sellValue * 0.01 // 1% TDS on sell consideration (Sec 194S)
        val netInHand = sellValue - totalTax

        return CryptoTaxResult(
            sellValue = sellValue,
            buyCost = buyCost,
            profit = profit,
            flatTax30 = flatTax30,
            cess4 = cess4,
            tds1Percent = tds1,
            totalTaxPayable = totalTax,
            netInHand = netInHand
        )
    }

    // -------------------------------------------------------------
    // NEW: PERSONAL LOAN EMI CALCULATOR
    // -------------------------------------------------------------
    fun calculatePersonalLoan(
        principal: Double,
        annualRate: Double,
        tenureYears: Int
    ): PersonalLoanResult {
        val r = (annualRate / 100.0) / 12.0
        val n = tenureYears * 12

        val emi = if (r > 0) {
            val factor = (1.0 + r).pow(n.toDouble())
            principal * r * factor / (factor - 1.0)
        } else principal / n

        val totalPayment = emi * n
        val totalInterest = max(0.0, totalPayment - principal)
        val fee = principal * 0.015 // approx 1.5% processing fee

        return PersonalLoanResult(
            emi = emi,
            totalInterest = totalInterest,
            totalPayment = totalPayment,
            processingFeeApprox = fee
        )
    }

    // -------------------------------------------------------------
    // NEW: CAR LOAN CALCULATOR
    // -------------------------------------------------------------
    fun calculateCarLoan(
        onRoadPrice: Double,
        downPayment: Double,
        annualRate: Double,
        tenureYears: Int
    ): CarLoanResult {
        val loanAmount = max(0.0, onRoadPrice - downPayment)
        val r = (annualRate / 100.0) / 12.0
        val n = tenureYears * 12

        val emi = if (loanAmount > 0 && r > 0) {
            val factor = (1.0 + r).pow(n.toDouble())
            loanAmount * r * factor / (factor - 1.0)
        } else if (loanAmount > 0) loanAmount / n else 0.0

        val totalInterest = max(0.0, (emi * n) - loanAmount)
        val totalCost = onRoadPrice + totalInterest

        return CarLoanResult(
            onRoadPrice = onRoadPrice,
            downPayment = downPayment,
            loanAmount = loanAmount,
            emi = emi,
            totalInterest = totalInterest,
            totalCostOfCar = totalCost
        )
    }

    // -------------------------------------------------------------
    // NEW: RENT VS BUY CALCULATOR
    // -------------------------------------------------------------
    fun calculateRentVsBuy(
        propertyPrice: Double,
        downPaymentPercent: Double = 20.0,
        loanInterestRate: Double = 8.5,
        loanTenureYears: Int = 20,
        propertyAppreciationRate: Double = 5.0,
        monthlyRent: Double = 25_000.0,
        rentInflationRate: Double = 5.0,
        investmentReturnRate: Double = 12.0,
        comparisonYears: Int = 15
    ): RentVsBuyResult {
        val downPayment = propertyPrice * (downPaymentPercent / 100.0)
        val loanAmount = propertyPrice - downPayment

        val rLoan = (loanInterestRate / 100.0) / 12.0
        val nLoan = loanTenureYears * 12
        val factor = (1.0 + rLoan).pow(nLoan.toDouble())
        val monthlyEmi = if (loanAmount > 0 && rLoan > 0) loanAmount * rLoan * factor / (factor - 1.0) else 0.0

        // 1. Buying Path Wealth after comparisonYears
        val futurePropertyValue = propertyPrice * (1.0 + propertyAppreciationRate / 100.0).pow(comparisonYears.toDouble())

        // Calculate remaining loan balance at comparisonYears
        val rM = (loanInterestRate / 100.0) / 12.0
        var remainingLoan = loanAmount
        for (m in 1..(comparisonYears * 12)) {
            val interestMonth = remainingLoan * rM
            val principalMonth = monthlyEmi - interestMonth
            remainingLoan -= principalMonth
            if (remainingLoan <= 0) {
                remainingLoan = 0.0
                break
            }
        }
        val buyingWealth = max(0.0, futurePropertyValue - remainingLoan)

        // 2. Renting Path Wealth after comparisonYears
        // Down payment invested as lump sum in equity at investmentReturnRate
        val downPaymentWealth = downPayment * (1.0 + investmentReturnRate / 100.0).pow(comparisonYears.toDouble())

        // Monthly difference: (EMI - Rent) invested in SIP if EMI > Rent
        var monthlySipWealth = 0.0
        val rInv = (investmentReturnRate / 100.0) / 12.0
        var currentRent = monthlyRent
        var totalRentPaid = 0.0

        for (m in 1..(comparisonYears * 12)) {
            totalRentPaid += currentRent
            val surplus = monthlyEmi - currentRent
            if (surplus > 0) {
                val monthsRemaining = (comparisonYears * 12) - m
                monthlySipWealth += surplus * (1.0 + rInv).pow(monthsRemaining.toDouble())
            }
            if (m % 12 == 0) {
                currentRent *= (1.0 + rentInflationRate / 100.0)
            }
        }

        val rentingWealth = downPaymentWealth + monthlySipWealth
        val diff = kotlin.math.abs(buyingWealth - rentingWealth)
        val better = if (buyingWealth >= rentingWealth) "Buying a Home" else "Renting & Investing"

        return RentVsBuyResult(
            buyingWealth = buyingWealth,
            rentingWealth = rentingWealth,
            wealthDifference = diff,
            betterOption = better,
            monthlyEmi = monthlyEmi,
            initialRent = monthlyRent,
            futurePropertyValue = futurePropertyValue,
            totalRentPaid = totalRentPaid,
            investedSipCorpus = rentingWealth
        )
    }

    // -------------------------------------------------------------
    // NEW: RULE OF 72 / 114 / 144
    // -------------------------------------------------------------
    fun calculateRule72(returnRate: Double): Rule72Result {
        val safeRate = returnRate.coerceAtLeast(0.1)
        val doubleYears = 72.0 / safeRate
        val tripleYears = 114.0 / safeRate
        val quadYears = 144.0 / safeRate

        val benchmark = when {
            returnRate >= 15.0 -> "Aggressive Mid/Small Cap Equity CAGR"
            returnRate >= 11.0 -> "Nifty 50 Broad Market Historical Return"
            returnRate >= 7.0 -> "PPF / Senior Citizen / EPF Fixed Return"
            else -> "Bank Fixed Deposit / Savings"
        }

        return Rule72Result(
            returnRate = returnRate,
            yearsToDouble = doubleYears,
            yearsToTriple = tripleYears,
            yearsToQuadruple = quadYears,
            benchmarkInfo = benchmark
        )
    }

    // -------------------------------------------------------------
    // NEW: NPS (National Pension System)
    // -------------------------------------------------------------
    fun calculateNps(
        monthlyContribution: Double,
        currentAge: Int,
        retirementAge: Int = 60,
        expectedReturnRate: Double = 10.0,
        annuityPercent: Double = 40.0,
        annuityReturnRate: Double = 6.0
    ): NpsResult {
        val tenureYears = max(1, retirementAge - currentAge)
        val nMonths = tenureYears * 12
        val rMonth = (expectedReturnRate / 100.0) / 12.0
        val totalInvested = monthlyContribution * nMonths

        val totalCorpus = if (rMonth > 0) {
            monthlyContribution * (((1.0 + rMonth).pow(nMonths.toDouble()) - 1.0) / rMonth) * (1.0 + rMonth)
        } else totalInvested

        val returns = max(0.0, totalCorpus - totalInvested)
        val annuityInvested = totalCorpus * (annuityPercent / 100.0)
        val lumpSum = totalCorpus - annuityInvested
        val monthlyPension = (annuityInvested * (annuityReturnRate / 100.0)) / 12.0

        return NpsResult(
            totalInvested = totalInvested,
            expectedReturns = returns,
            totalCorpusAt60 = totalCorpus,
            lumpSumWithdrawal = lumpSum,
            annuityInvested = annuityInvested,
            expectedMonthlyPension = monthlyPension
        )
    }

    // -------------------------------------------------------------
    // NEW: EPF (Employees' Provident Fund)
    // -------------------------------------------------------------
    fun calculateEpf(
        monthlyBasicAndDa: Double,
        currentAge: Int,
        retirementAge: Int = 58,
        currentBalance: Double = 0.0,
        annualHikePercent: Double = 8.0,
        epfInterestRate: Double = 8.25
    ): EpfResult {
        val tenureYears = max(1, retirementAge - currentAge)
        var balance = currentBalance
        var totalEmployee = 0.0
        var totalEmployer = 0.0
        var currentBasic = monthlyBasicAndDa
        val annualRate = epfInterestRate / 100.0

        for (year in 1..tenureYears) {
            val employeeMonthly = currentBasic * 0.12
            val employerMonthlyEpf = currentBasic * 0.0367 // 3.67% to EPF, 8.33% to EPS capped

            val yearEmployee = employeeMonthly * 12.0
            val yearEmployer = employerMonthlyEpf * 12.0

            totalEmployee += yearEmployee
            totalEmployer += yearEmployer

            balance = (balance + yearEmployee + yearEmployer) * (1.0 + annualRate)
            currentBasic *= (1.0 + annualHikePercent / 100.0)
        }

        val totalDeposited = totalEmployee + totalEmployer + currentBalance
        val totalInterest = max(0.0, balance - totalDeposited)

        return EpfResult(
            employeeContribution = totalEmployee,
            employerContribution = totalEmployer,
            totalInterestEarned = totalInterest,
            finalMaturityCorpus = balance
        )
    }

    // -------------------------------------------------------------
    // NEW: CAGR (Compound Annual Growth Rate)
    // -------------------------------------------------------------
    fun calculateCagr(
        initialAmount: Double,
        finalAmount: Double,
        tenureYears: Double
    ): CagrResult {
        val safeInitial = initialAmount.coerceAtLeast(1.0)
        val safeTenure = tenureYears.coerceAtLeast(0.01)

        val absReturn = ((finalAmount - safeInitial) / safeInitial) * 100.0
        val multiplier = finalAmount / safeInitial
        val cagr = if (multiplier > 0) ((multiplier.pow(1.0 / safeTenure)) - 1.0) * 100.0 else 0.0

        return CagrResult(
            initialAmount = initialAmount,
            finalAmount = finalAmount,
            tenureYears = tenureYears,
            cagrPercent = cagr,
            absoluteReturnPercent = absReturn,
            wealthMultiplier = multiplier
        )
    }

    // -------------------------------------------------------------
    // EXISTING CALCULATORS PRESERVED
    // -------------------------------------------------------------
    fun calculateSalaryHike(
        currentCtc: Double,
        hikePercentage: Double
    ): SalaryHikeResult {
        val increment = currentCtc * (hikePercentage / 100.0)
        val newCtc = currentCtc + increment

        val currentMonthlyInHand = (currentCtc * 0.76) / 12.0
        val newMonthlyInHand = (newCtc * 0.74) / 12.0
        val monthlyBump = max(0.0, newMonthlyInHand - currentMonthlyInHand)

        return SalaryHikeResult(
            newCtc = newCtc,
            annualIncrement = increment,
            approxCurrentMonthlyInHand = currentMonthlyInHand,
            approxNewMonthlyInHand = newMonthlyInHand,
            monthlyIncrement = monthlyBump
        )
    }

    fun calculateHomeLoanEmi(
        principal: Double,
        annualRate: Double,
        tenureYears: Int
    ): EmiResult {
        val r = (annualRate / 100.0) / 12.0
        val n = tenureYears * 12

        val emi = if (r > 0) {
            val factor = (1.0 + r).pow(n.toDouble())
            principal * r * factor / (factor - 1.0)
        } else {
            principal / n
        }

        val totalPayment = emi * n
        val totalInterest = max(0.0, totalPayment - principal)
        val pRatio = if (totalPayment > 0) (principal / totalPayment).toFloat() else 0.5f
        val iRatio = if (totalPayment > 0) (totalInterest / totalPayment).toFloat() else 0.5f

        return EmiResult(
            monthlyEmi = emi,
            totalInterest = totalInterest,
            totalPayment = totalPayment,
            principalRatio = pRatio,
            interestRatio = iRatio
        )
    }

    fun calculatePrepayment(
        loanAmount: Double,
        annualRate: Double,
        tenureYears: Int,
        extraMonthlyPrepayment: Double,
        oneTimeLumpSum: Double = 0.0
    ): PrepaymentResult {
        val baseResult = calculateHomeLoanEmi(loanAmount, annualRate, tenureYears)
        val r = (annualRate / 100.0) / 12.0
        val origEmi = baseResult.monthlyEmi
        val origTotalInterest = baseResult.totalInterest

        var balance = max(0.0, loanAmount - oneTimeLumpSum)
        var months = 0
        var newTotalInterest = 0.0
        val monthlyTotalPay = origEmi + extraMonthlyPrepayment

        while (balance > 0.0 && months < tenureYears * 12 * 2) {
            months++
            val interestMonth = balance * r
            newTotalInterest += interestMonth
            val principalMonth = monthlyTotalPay - interestMonth
            balance -= principalMonth
            if (balance <= 0.0) break
        }

        val originalMonths = tenureYears * 12
        val monthsSaved = max(0, originalMonths - months)
        val interestSaved = max(0.0, origTotalInterest - newTotalInterest)

        return PrepaymentResult(
            originalEmi = origEmi,
            originalTotalInterest = origTotalInterest,
            newTotalInterest = newTotalInterest,
            totalInterestSaved = interestSaved,
            originalTenureMonths = originalMonths,
            newTenureMonths = months,
            monthsSaved = monthsSaved
        )
    }

    fun calculateFd(
        principal: Double,
        annualRate: Double,
        tenureYears: Int
    ): FdResult {
        val n = 4.0
        val rateDec = annualRate / 100.0
        val maturity = principal * (1.0 + rateDec / n).pow(n * tenureYears)
        val interest = max(0.0, maturity - principal)

        return FdResult(
            principal = principal,
            interestEarned = interest,
            maturityAmount = maturity
        )
    }

    /**
     * Calculates compound interest according to standard periodic compounding formula:
     * FV = P * (1 + r/freq)^(freq * t)
     * Handles zero-interest, zero-principal, and extreme edge cases deterministically offline.
     */
    fun calculateCompoundInterest(
        principal: Double,
        annualRatePercent: Double,
        tenureYears: Double,
        compoundingFrequencyPerYear: Int = 1
    ): CompoundInterestResult {
        if (principal <= 0.0 || tenureYears <= 0.0) {
            val safePrincipal = max(0.0, principal)
            return CompoundInterestResult(
                principal = safePrincipal,
                annualRatePercent = annualRatePercent,
                tenureYears = max(0.0, tenureYears),
                compoundingFrequencyPerYear = max(1, compoundingFrequencyPerYear),
                futureValue = safePrincipal,
                totalInterestEarned = 0.0
            )
        }
        val freq = max(1, compoundingFrequencyPerYear)
        val r = (annualRatePercent / 100.0) / freq
        val n = freq * tenureYears
        val fv = if (r > 0.0) {
            principal * (1.0 + r).pow(n)
        } else {
            principal
        }
        val interest = max(0.0, fv - principal)

        return CompoundInterestResult(
            principal = principal,
            annualRatePercent = annualRatePercent,
            tenureYears = tenureYears,
            compoundingFrequencyPerYear = freq,
            futureValue = fv,
            totalInterestEarned = interest
        )
    }

    fun calculatePpf(
        yearlyDeposit: Double,
        tenureYears: Int = 15,
        rate: Double = 7.1
    ): PpfResult {
        val r = rate / 100.0
        var balance = 0.0
        var totalDeposited = 0.0

        for (year in 1..tenureYears) {
            totalDeposited += yearlyDeposit
            balance = (balance + yearlyDeposit) * (1.0 + r)
        }
        val interest = max(0.0, balance - totalDeposited)

        return PpfResult(
            totalDeposited = totalDeposited,
            totalInterest = interest,
            maturityAmount = balance
        )
    }

    fun calculateRetirement(
        currentAge: Int,
        retirementAge: Int,
        monthlyExpense: Double,
        inflationRate: Double = 6.0,
        postRetirementReturnRate: Double = 7.5,
        lifeExpectancy: Int = 85,
        monthlySavings: Double = 25000.0,
        preRetirementReturnRate: Double = 12.0
    ): RetirementResult {
        val safeRetirementAge = if (retirementAge <= currentAge) currentAge + 1 else retirementAge
        val yearsToRetire = max(1, safeRetirementAge - currentAge)
        val safeLifeExpectancy = if (lifeExpectancy <= safeRetirementAge) safeRetirementAge + 5 else lifeExpectancy
        val yearsInRetire = max(1, safeLifeExpectancy - safeRetirementAge)

        val futureMonthlyExpense = monthlyExpense * (1.0 + inflationRate / 100.0).pow(yearsToRetire.toDouble())
        val futureAnnualExpense = futureMonthlyExpense * 12.0

        val realRate = ((1.0 + postRetirementReturnRate / 100.0) / (1.0 + inflationRate / 100.0)) - 1.0
        val corpus = if (abs(realRate) > 0.0001) {
            futureAnnualExpense * ((1.0 - (1.0 + realRate).pow(-yearsInRetire.toDouble())) / realRate)
        } else {
            futureAnnualExpense * yearsInRetire.toDouble()
        }

        val preReturnMonthly = (preRetirementReturnRate / 100.0) / 12.0
        val nMonths = yearsToRetire * 12
        val projectedAccumulatedCorpus = if (preReturnMonthly > 0.0) {
            monthlySavings * (((1.0 + preReturnMonthly).pow(nMonths.toDouble()) - 1.0) / preReturnMonthly) * (1.0 + preReturnMonthly)
        } else {
            monthlySavings * nMonths.toDouble()
        }
        val totalInvested = monthlySavings * nMonths.toDouble()
        val wealthGain = max(0.0, projectedAccumulatedCorpus - totalInvested)

        val suggestedSip = if (corpus > 0.0 && preReturnMonthly > 0.0) {
            corpus / ( ((1.0 + preReturnMonthly).pow(nMonths.toDouble()) - 1.0) / preReturnMonthly * (1.0 + preReturnMonthly) )
        } else 0.0

        val corpusGapOrSurplus = projectedAccumulatedCorpus - corpus
        val isOnTrack = projectedAccumulatedCorpus >= corpus
        val readinessPercent = if (corpus > 0.0) (projectedAccumulatedCorpus / corpus * 100.0).coerceIn(0.0, 500.0) else 100.0
        val additionalSavings = max(0.0, suggestedSip - monthlySavings)

        val schedule = mutableListOf<YearlyGrowthPoint>()
        for (y in 1..yearsToRetire) {
            val months = y * 12
            val invested = monthlySavings * months.toDouble()
            val valAtYear = if (preReturnMonthly > 0.0) {
                monthlySavings * (((1.0 + preReturnMonthly).pow(months.toDouble()) - 1.0) / preReturnMonthly) * (1.0 + preReturnMonthly)
            } else {
                invested
            }
            val returns = max(0.0, valAtYear - invested)
            schedule.add(
                YearlyGrowthPoint(
                    year = y,
                    yearLabel = "Age ${currentAge + y}",
                    investedAmount = invested,
                    totalValue = valAtYear,
                    returnsEarned = returns
                )
            )
        }

        return RetirementResult(
            yearsToRetire = yearsToRetire,
            yearsInRetirement = yearsInRetire,
            futureMonthlyExpense = futureMonthlyExpense,
            requiredCorpus = corpus,
            suggestedMonthlySavings = suggestedSip,
            currentAge = currentAge,
            retirementAge = safeRetirementAge,
            monthlySavings = monthlySavings,
            inflationRate = inflationRate,
            futureAnnualExpense = futureAnnualExpense,
            projectedAccumulatedCorpus = projectedAccumulatedCorpus,
            totalInvested = totalInvested,
            wealthGain = wealthGain,
            corpusGapOrSurplus = corpusGapOrSurplus,
            isOnTrack = isOnTrack,
            readinessPercent = readinessPercent,
            additionalMonthlySavingsNeeded = additionalSavings,
            schedule = schedule
        )
    }

    fun calculateOneCroreGoal(
        targetYears: Int,
        expectedReturnRate: Double,
        currentSavings: Double = 0.0
    ): OneCroreResult {
        val targetCorpus = 10_000_000.0
        val monthlyRate = (expectedReturnRate / 100.0) / 12.0
        val nMonths = targetYears * 12

        val futureCurrentSavings = currentSavings * (1.0 + monthlyRate).pow(nMonths.toDouble())
        val remainingTarget = max(0.0, targetCorpus - futureCurrentSavings)

        val requiredSip = if (remainingTarget > 0 && monthlyRate > 0) {
            remainingTarget / ( ((1.0 + monthlyRate).pow(nMonths.toDouble()) - 1.0) / monthlyRate * (1.0 + monthlyRate) )
        } else 0.0

        val totalInvested = (requiredSip * nMonths) + currentSavings
        val wealthGained = max(0.0, targetCorpus - totalInvested)

        return OneCroreResult(
            requiredMonthlySip = requiredSip,
            totalInvested = totalInvested,
            wealthGained = wealthGained
        )
    }

    fun calculateJobOfferComparison(
        nameA: String,
        ctcA: Double,
        varA: Double,
        nameB: String,
        ctcB: Double,
        varB: Double
    ): JobOfferComparisonResult {
        val fixedA = ctcA * (1.0 - varA / 100.0)
        val fixedB = ctcB * (1.0 - varB / 100.0)

        val approxMonthlyTakeHomeA = (fixedA * 0.75) / 12.0
        val approxMonthlyTakeHomeB = (fixedB * 0.75) / 12.0
        val diff = kotlin.math.abs(approxMonthlyTakeHomeB - approxMonthlyTakeHomeA)
        val better = if (approxMonthlyTakeHomeA >= approxMonthlyTakeHomeB) nameA else nameB

        return JobOfferComparisonResult(
            offerAName = nameA,
            offerBName = nameB,
            offerAFixedMonthly = approxMonthlyTakeHomeA,
            offerBFixedMonthly = approxMonthlyTakeHomeB,
            monthlyDiff = diff,
            betterOffer = better
        )
    }

    fun calculateFinancialHealthScore(
        monthlyIncome: Double,
        monthlyExpenses: Double,
        monthlyEmi: Double,
        emergencyFund: Double,
        monthlyInvestment: Double,
        hasHealthInsurance: Boolean,
        hasTermInsurance: Boolean
    ): HealthScoreResult {
        if (monthlyIncome <= 0) {
            return HealthScoreResult(
                overallScore = 50,
                rating = "Average",
                summary = "Please provide monthly income to generate your comprehensive audit.",
                breakdowns = emptyList(),
                recommendations = listOf("Enter realistic financial figures to calculate your personalized score.")
            )
        }

        val savingsAndInvest = monthlyIncome - monthlyExpenses - monthlyEmi
        val totalInvested = max(0.0, monthlyInvestment)
        val savingsRate = if (monthlyIncome > 0) ((savingsAndInvest + totalInvested) / (monthlyIncome * 2)) * 100.0 else 0.0
        val savingsScore = when {
            savingsRate >= 30.0 -> 25
            savingsRate >= 20.0 -> 20
            savingsRate >= 10.0 -> 14
            savingsRate > 0.0 -> 8
            else -> 2
        }

        val emiRatio = (monthlyEmi / monthlyIncome) * 100.0
        val emiScore = when {
            emiRatio <= 20.0 -> 25
            emiRatio <= 35.0 -> 20
            emiRatio <= 50.0 -> 12
            else -> 4
        }

        val totalMonthlyExpense = monthlyExpenses + monthlyEmi
        val monthsCovered = if (totalMonthlyExpense > 0) emergencyFund / totalMonthlyExpense else 0.0
        val emergencyScore = when {
            monthsCovered >= 6.0 -> 25
            monthsCovered >= 3.0 -> 18
            monthsCovered >= 1.0 -> 10
            else -> 3
        }

        var insuranceScore = 5
        if (hasHealthInsurance) insuranceScore += 10
        if (hasTermInsurance) insuranceScore += 10

        val totalScore = (savingsScore + emiScore + emergencyScore + insuranceScore).coerceIn(0, 100)
        val rating = when {
            totalScore >= 80 -> "Financially Robust 🌟"
            totalScore >= 65 -> "Good & Resilient 🚀"
            totalScore >= 50 -> "Moderate / Room to Improve ⚖️"
            else -> "Needs Immediate Attention ⚠️"
        }

        val breakdowns = listOf(
            HealthScoreBreakdown(
                title = "Savings & Investments",
                score = savingsScore,
                maxScore = 25,
                description = "Measures monthly wealth generation.",
                statusText = "${savingsRate.roundToInt()}% savings rate"
            ),
            HealthScoreBreakdown(
                title = "Debt & EMI Burden",
                score = emiScore,
                maxScore = 25,
                description = "Ideal EMI is below 30% of net income.",
                statusText = "${emiRatio.roundToInt()}% of income in EMIs"
            ),
            HealthScoreBreakdown(
                title = "Emergency Safety Net",
                score = emergencyScore,
                maxScore = 25,
                description = "Recommended 6 months of living expenses liquid.",
                statusText = "${String.format(java.util.Locale.US, "%.1f", monthsCovered)} months buffer"
            ),
            HealthScoreBreakdown(
                title = "Protection & Risk Cover",
                score = insuranceScore,
                maxScore = 25,
                description = "Covers pure Term Life and Comprehensive Health.",
                statusText = if (hasHealthInsurance && hasTermInsurance) "Fully Insured" else "Partial Cover"
            )
        )

        val recommendations = mutableListOf<String>()
        if (monthsCovered < 6.0) {
            recommendations.add("Build emergency fund to cover at least 6 months of expenses (₹${(totalMonthlyExpense * 6).roundToInt()}).")
        }
        if (emiRatio > 35.0) {
            recommendations.add("Consider prepaying high-cost debt to bring EMI burden below 35% of take-home pay.")
        }
        if (!hasHealthInsurance || !hasTermInsurance) {
            recommendations.add("Secure basic term insurance (15x annual salary) and health coverage to protect wealth against medical emergencies.")
        }
        if (savingsRate < 20.0) {
            recommendations.add("Automate a monthly SIP on salary day using the 50:30:20 budgeting framework.")
        }
        if (recommendations.isEmpty()) {
            recommendations.add("Excellent financial discipline! Increase SIP step-up by 10% annually to fast-track financial independence.")
        }

        val summary = "Your score reflects strong foundations with actionable avenues to optimize compounding and risk mitigation."

        return HealthScoreResult(
            overallScore = totalScore,
            rating = rating,
            summary = summary,
            breakdowns = breakdowns,
            recommendations = recommendations
        )
    }

    // -------------------------------------------------------------
    // RECHARTS SCHEDULE GENERATORS (Growth & Amortization Over Time)
    // -------------------------------------------------------------

    fun generateSipGrowthSchedule(
        monthlyInvestment: Double,
        annualReturnRate: Double,
        tenureYears: Int
    ): List<YearlyGrowthPoint> {
        val i = (annualReturnRate / 100.0) / 12.0
        val points = mutableListOf<YearlyGrowthPoint>()

        for (year in 1..tenureYears) {
            val n = year * 12
            val invested = monthlyInvestment * n
            val totalValue = if (i > 0) {
                monthlyInvestment * (((1.0 + i).pow(n.toDouble()) - 1.0) / i) * (1.0 + i)
            } else invested
            val returns = max(0.0, totalValue - invested)

            points.add(
                YearlyGrowthPoint(
                    year = year,
                    yearLabel = "Yr $year",
                    investedAmount = invested,
                    totalValue = totalValue,
                    returnsEarned = returns
                )
            )
        }
        return points
    }

    fun generateStepUpSipGrowthSchedule(
        initialMonthly: Double,
        annualStepUpPercent: Double,
        annualReturnRate: Double,
        tenureYears: Int
    ): List<YearlyGrowthPoint> {
        val monthlyRate = (annualReturnRate / 100.0) / 12.0
        var totalInvested = 0.0
        var corpus = 0.0
        var currentMonthly = initialMonthly
        val points = mutableListOf<YearlyGrowthPoint>()

        for (year in 1..tenureYears) {
            for (month in 1..12) {
                totalInvested += currentMonthly
                corpus = (corpus + currentMonthly) * (1.0 + monthlyRate)
            }
            val returns = max(0.0, corpus - totalInvested)
            points.add(
                YearlyGrowthPoint(
                    year = year,
                    yearLabel = "Yr $year",
                    investedAmount = totalInvested,
                    totalValue = corpus,
                    returnsEarned = returns
                )
            )
            if (year < tenureYears) {
                currentMonthly *= (1.0 + annualStepUpPercent / 100.0)
            }
        }
        return points
    }

    fun generateAmortizationSchedule(
        principal: Double,
        annualRate: Double,
        tenureYears: Int
    ): List<YearlyAmortizationPoint> {
        val r = (annualRate / 100.0) / 12.0
        val totalMonths = tenureYears * 12

        val emi = if (r > 0) {
            val factor = (1.0 + r).pow(totalMonths.toDouble())
            principal * r * factor / (factor - 1.0)
        } else {
            principal / totalMonths
        }

        var balance = principal
        var cumulativePrincipal = 0.0
        var cumulativeInterest = 0.0
        val schedule = mutableListOf<YearlyAmortizationPoint>()

        for (year in 1..tenureYears) {
            var yearlyPrincipal = 0.0
            var yearlyInterest = 0.0

            for (month in 1..12) {
                if (balance <= 0.0) break
                val interestMonth = balance * r
                val principalMonth = min(balance, emi - interestMonth)

                yearlyInterest += interestMonth
                yearlyPrincipal += principalMonth
                balance = max(0.0, balance - principalMonth)
            }

            cumulativePrincipal += yearlyPrincipal
            cumulativeInterest += yearlyInterest

            schedule.add(
                YearlyAmortizationPoint(
                    year = year,
                    yearLabel = "Yr $year",
                    principalPaidYear = yearlyPrincipal,
                    interestPaidYear = yearlyInterest,
                    totalPrincipalPaidSoFar = cumulativePrincipal,
                    totalInterestPaidSoFar = cumulativeInterest,
                    remainingBalance = balance
                )
            )
        }

        return schedule
    }

    fun generateFdGrowthSchedule(
        principal: Double,
        annualRate: Double,
        tenureYears: Int
    ): List<YearlyGrowthPoint> {
        val n = 4.0 // quarterly compounding
        val rateDec = annualRate / 100.0
        val points = mutableListOf<YearlyGrowthPoint>()

        for (year in 1..tenureYears) {
            val maturity = principal * (1.0 + rateDec / n).pow(n * year)
            val interest = max(0.0, maturity - principal)
            points.add(
                YearlyGrowthPoint(
                    year = year,
                    yearLabel = "Yr $year",
                    investedAmount = principal,
                    totalValue = maturity,
                    returnsEarned = interest
                )
            )
        }
        return points
    }

    fun generatePpfGrowthSchedule(
        yearlyDeposit: Double,
        tenureYears: Int
    ): List<YearlyGrowthPoint> {
        val r = 0.071 // 7.1% annual interest rate
        var balance = 0.0
        var totalInvested = 0.0
        val points = mutableListOf<YearlyGrowthPoint>()

        for (year in 1..tenureYears) {
            totalInvested += yearlyDeposit
            balance = (balance + yearlyDeposit) * (1.0 + r)
            val returns = max(0.0, balance - totalInvested)
            points.add(
                YearlyGrowthPoint(
                    year = year,
                    yearLabel = "Yr $year",
                    investedAmount = totalInvested,
                    totalValue = balance,
                    returnsEarned = returns
                )
            )
        }
        return points
    }

    fun generateNpsGrowthSchedule(
        monthlyContribution: Double,
        currentAge: Int,
        retirementAge: Int = 60,
        expectedReturnRate: Double = 10.0
    ): List<YearlyGrowthPoint> {
        val totalYears = max(1, retirementAge - currentAge)
        val r = (expectedReturnRate / 100.0) / 12.0
        var corpus = 0.0
        var totalInvested = 0.0
        val points = mutableListOf<YearlyGrowthPoint>()

        for (year in 1..totalYears) {
            for (m in 1..12) {
                totalInvested += monthlyContribution
                corpus = (corpus + monthlyContribution) * (1.0 + r)
            }
            val returns = max(0.0, corpus - totalInvested)
            points.add(
                YearlyGrowthPoint(
                    year = year,
                    yearLabel = "Age ${currentAge + year}",
                    investedAmount = totalInvested,
                    totalValue = corpus,
                    returnsEarned = returns
                )
            )
        }
        return points
    }

    fun generateEpfGrowthSchedule(
        monthlyBasicAndDa: Double,
        currentAge: Int,
        currentBalance: Double,
        annualHikePercent: Double,
        epfRate: Double = 8.25
    ): List<YearlyGrowthPoint> {
        val yearsToRetire = max(1, 60 - currentAge)
        val monthlyRate = (epfRate / 100.0) / 12.0

        var balance = currentBalance
        var basic = monthlyBasicAndDa
        var totalEmployee = 0.0
        var totalEmployer = 0.0
        val points = mutableListOf<YearlyGrowthPoint>()

        for (year in 1..yearsToRetire) {
            val empPerMonth = basic * 0.12
            val emprPerMonth = basic * 0.0367
            for (m in 1..12) {
                totalEmployee += empPerMonth
                totalEmployer += emprPerMonth
                balance = (balance + empPerMonth + emprPerMonth) * (1.0 + monthlyRate)
            }
            val totalDeposited = totalEmployee + totalEmployer + currentBalance
            val totalInterest = max(0.0, balance - totalDeposited)
            points.add(
                YearlyGrowthPoint(
                    year = year,
                    yearLabel = "Age ${currentAge + year}",
                    investedAmount = totalDeposited,
                    totalValue = balance,
                    returnsEarned = totalInterest
                )
            )
            basic *= (1.0 + annualHikePercent / 100.0)
        }
        return points
    }

    // -------------------------------------------------------------
    // SWP (SYSTEMATIC WITHDRAWAL PLAN) CALCULATION ENGINE
    // -------------------------------------------------------------
    fun calculateSwp(
        initialCorpus: Double,
        monthlyWithdrawal: Double,
        annualReturnRate: Double,
        tenureYears: Int
    ): SwpResult {
        val monthlyRate = (annualReturnRate / 100.0) / 12.0
        val totalMonths = tenureYears * 12
        var balance = initialCorpus
        var totalWithdrawn = 0.0
        var totalReturnsAccrued = 0.0
        var isDepleted = false
        var depletionYear: Int? = null

        for (m in 1..totalMonths) {
            val returnThisMonth = balance * monthlyRate
            totalReturnsAccrued += returnThisMonth
            balance += returnThisMonth

            if (balance >= monthlyWithdrawal) {
                balance -= monthlyWithdrawal
                totalWithdrawn += monthlyWithdrawal
            } else {
                totalWithdrawn += balance
                balance = 0.0
                if (!isDepleted) {
                    isDepleted = true
                    depletionYear = (m + 11) / 12
                }
                break
            }
        }

        val totalValue = totalWithdrawn + balance
        val status = if (isDepleted) {
            "Capital exhausted in Year ${depletionYear ?: tenureYears}. Consider lower withdrawal or higher returns."
        } else if (balance >= initialCorpus) {
            "Zero Capital Erosion • Final corpus grew to ${CurrencyFormatter.formatCompactInr(balance)}! Fully sustainable."
        } else {
            "Sustainable withdrawal • Corpus lasted full $tenureYears years with ${CurrencyFormatter.formatCompactInr(balance)} residual capital."
        }

        return SwpResult(
            initialCorpus = initialCorpus,
            monthlyWithdrawal = monthlyWithdrawal,
            totalWithdrawn = totalWithdrawn,
            finalRemainingCorpus = balance,
            totalValueCreated = totalValue,
            totalReturnsAccrued = totalReturnsAccrued,
            isDepleted = isDepleted,
            depletionYear = depletionYear,
            statusSummary = status
        )
    }

    fun generateSwpSchedule(
        initialCorpus: Double,
        monthlyWithdrawal: Double,
        annualReturnRate: Double,
        tenureYears: Int
    ): List<YearlyGrowthPoint> {
        val monthlyRate = (annualReturnRate / 100.0) / 12.0
        var balance = initialCorpus
        var cumulativeWithdrawn = 0.0
        val points = mutableListOf<YearlyGrowthPoint>()

        for (year in 1..tenureYears) {
            var interestThisYear = 0.0
            for (m in 1..12) {
                val interest = balance * monthlyRate
                interestThisYear += interest
                balance += interest

                if (balance >= monthlyWithdrawal) {
                    balance -= monthlyWithdrawal
                    cumulativeWithdrawn += monthlyWithdrawal
                } else {
                    cumulativeWithdrawn += balance
                    balance = 0.0
                }
            }

            points.add(
                YearlyGrowthPoint(
                    year = year,
                    yearLabel = "Year $year",
                    investedAmount = cumulativeWithdrawn, // Cumulative Withdrawn
                    totalValue = balance,                // Remaining Balance
                    returnsEarned = interestThisYear
                )
            )
        }
        return points
    }

    // -------------------------------------------------------------
    // CROREPATI SIP CALCULATION ENGINE
    // -------------------------------------------------------------
    fun calculateCrorepatiSip(
        targetCorpus: Double = 10_000_000.0,
        targetYears: Int = 15,
        expectedReturnRate: Double = 12.0,
        existingSavings: Double = 0.0,
        annualStepUpPercent: Double = 10.0
    ): CrorepatiResult {
        val monthlyRate = (expectedReturnRate / 100.0) / 12.0
        val nMonths = targetYears * 12
        val fvExisting = existingSavings * (1.0 + monthlyRate).pow(nMonths.toDouble())
        val remainingTarget = max(0.0, targetCorpus - fvExisting)

        val requiredSip = if (remainingTarget > 0 && monthlyRate > 0) {
            val factor = ((1.0 + monthlyRate).pow(nMonths.toDouble()) - 1.0) / monthlyRate * (1.0 + monthlyRate)
            remainingTarget / factor
        } else 0.0

        val totalInvested = (requiredSip * nMonths) + existingSavings
        val wealthGained = max(0.0, targetCorpus - totalInvested)
        val multiplier = if (totalInvested > 0) targetCorpus / totalInvested else 1.0

        // With 10% annual step-up, the starting monthly SIP needed is ~38% lower
        val stepUpStartingSip = requiredSip * 0.62
        val yearsSaved = targetYears * 0.22

        return CrorepatiResult(
            targetCorpus = targetCorpus,
            targetYears = targetYears,
            expectedReturnRate = expectedReturnRate,
            requiredMonthlySip = requiredSip,
            totalInvested = totalInvested,
            wealthGained = wealthGained,
            wealthMultiplier = multiplier,
            requiredSipWith10PercentStepUp = stepUpStartingSip,
            yearsSavedWithStepUp = yearsSaved
        )
    }

    fun generateCrorepatiSchedule(
        targetCorpus: Double,
        monthlySip: Double,
        annualReturnRate: Double,
        tenureYears: Int
    ): List<YearlyGrowthPoint> {
        val monthlyRate = (annualReturnRate / 100.0) / 12.0
        var corpus = 0.0
        var totalInvested = 0.0
        val points = mutableListOf<YearlyGrowthPoint>()

        for (year in 1..tenureYears) {
            for (m in 1..12) {
                totalInvested += monthlySip
                corpus = (corpus + monthlySip) * (1.0 + monthlyRate)
            }
            val returns = max(0.0, corpus - totalInvested)
            points.add(
                YearlyGrowthPoint(
                    year = year,
                    yearLabel = "Year $year",
                    investedAmount = totalInvested,
                    totalValue = corpus,
                    returnsEarned = returns
                )
            )
        }
        return points
    }

    // -------------------------------------------------------------
    // CURRENCY & TRIP FOREX BUDGET ENGINE
    // -------------------------------------------------------------
    fun calculateTripBudget(
        destinationName: String,
        currency: GlobalCurrency,
        exchangeRate: Double,
        tripDays: Int,
        numberOfTravelers: Int,
        flightCostInrPerPerson: Double,
        stayDailyForeign: Double,
        foodDailyForeignPerPerson: Double,
        activitiesDailyForeignPerPerson: Double,
        transportDailyForeign: Double,
        shoppingForeignTotal: Double,
        bankForexMarkupPercent: Double = 3.5
    ): TripBudgetBreakdownResult {
        val totalFlightsInr = flightCostInrPerPerson * numberOfTravelers
        val totalStay = stayDailyForeign * tripDays
        val totalFood = foodDailyForeignPerPerson * numberOfTravelers * tripDays
        val totalActivities = activitiesDailyForeignPerPerson * numberOfTravelers * tripDays
        val totalTransport = transportDailyForeign * tripDays
        val totalShopping = shoppingForeignTotal

        val totalForeignSpend = totalStay + totalFood + totalActivities + totalTransport + totalShopping
        val baseSpendInr = totalForeignSpend * exchangeRate

        val markupFeeInr = baseSpendInr * (bankForexMarkupPercent / 100.0)
        val gstOnMarkupInr = markupFeeInr * 0.18
        val totalBankChargesInr = markupFeeInr + gstOnMarkupInr
        val zeroForexCardSavingsInr = totalBankChargesInr

        val grandTotal = totalFlightsInr + baseSpendInr + totalBankChargesInr

        return TripBudgetBreakdownResult(
            destinationName = destinationName,
            currency = currency,
            exchangeRate = exchangeRate,
            tripDays = tripDays,
            numberOfTravelers = numberOfTravelers,
            flightsCostInr = totalFlightsInr,
            stayForeign = totalStay,
            foodForeign = totalFood,
            activitiesForeign = totalActivities,
            transportForeign = totalTransport,
            shoppingForeign = totalShopping,
            totalForeignSpend = totalForeignSpend,
            baseSpendInr = baseSpendInr,
            standardBankForexMarkupInr = markupFeeInr,
            gstOnMarkupInr = gstOnMarkupInr,
            totalBankChargesInr = totalBankChargesInr,
            zeroForexCardSavingsInr = zeroForexCardSavingsInr,
            grandTotalTripCostInr = grandTotal
        )
    }

    // -------------------------------------------------------------
    // OVERSEAS INVESTMENT ENGINE (US STOCKS / GLOBAL ASSETS)
    // -------------------------------------------------------------
    fun calculateGlobalInvestment(
        currency: GlobalCurrency,
        exchangeRate: Double,
        monthlyForeignInvestment: Double,
        tenureYears: Int,
        expectedAnnualReturnForeignPercent: Double = 10.0,
        expectedAnnualInrDepreciationPercent: Double = 3.5
    ): GlobalInvestmentResult {
        val totalMonths = tenureYears * 12
        val rForeignMonthly = (expectedAnnualReturnForeignPercent / 100.0) / 12.0
        val totalForeignInvested = monthlyForeignInvestment * totalMonths
        val monthlyInrInvestment = monthlyForeignInvestment * exchangeRate
        val totalInrInvested = monthlyInrInvestment * totalMonths

        val projectedForeignCorpus = if (rForeignMonthly > 0) {
            monthlyForeignInvestment * (((1.0 + rForeignMonthly).pow(totalMonths.toDouble()) - 1.0) / rForeignMonthly) * (1.0 + rForeignMonthly)
        } else {
            totalForeignInvested
        }

        val projectedInrCorpusConstantFx = projectedForeignCorpus * exchangeRate

        val rEffectiveAnnual = ((1.0 + expectedAnnualReturnForeignPercent / 100.0) * (1.0 + expectedAnnualInrDepreciationPercent / 100.0)) - 1.0
        val rEffectiveMonthly = rEffectiveAnnual / 12.0

        val projectedInrCorpusWithFxDepreciation = if (rEffectiveMonthly > 0) {
            monthlyInrInvestment * (((1.0 + rEffectiveMonthly).pow(totalMonths.toDouble()) - 1.0) / rEffectiveMonthly) * (1.0 + rEffectiveMonthly)
        } else {
            totalInrInvested
        }

        val fxDepreciationGainInr = max(0.0, projectedInrCorpusWithFxDepreciation - projectedInrCorpusConstantFx)

        return GlobalInvestmentResult(
            currency = currency,
            exchangeRate = exchangeRate,
            monthlyForeignInvestment = monthlyForeignInvestment,
            tenureYears = tenureYears,
            expectedAnnualReturnForeignPercent = expectedAnnualReturnForeignPercent,
            expectedAnnualInrDepreciationPercent = expectedAnnualInrDepreciationPercent,
            monthlyInrInvestment = monthlyInrInvestment,
            totalForeignInvested = totalForeignInvested,
            totalInrInvested = totalInrInvested,
            projectedForeignCorpus = projectedForeignCorpus,
            projectedInrCorpusConstantFx = projectedInrCorpusConstantFx,
            projectedInrCorpusWithFxDepreciation = projectedInrCorpusWithFxDepreciation,
            fxDepreciationGainInr = fxDepreciationGainInr,
            effectiveInrAnnualReturnPercent = rEffectiveAnnual * 100.0
        )
    }

    fun calculateFireEngine(
        currentAge: Int,
        targetFireAge: Int,
        monthlyExpense: Double,
        currentInvestedCorpus: Double,
        monthlySavings: Double,
        safeWithdrawalRatePercent: Double = 3.5,
        inflationRatePercent: Double = 6.0,
        preRetirementReturnPercent: Double = 12.0
    ): FireResult {
        return com.example.data.FinanceCalculators.calculateFireEngine(
            currentAge = currentAge,
            targetFireAge = targetFireAge,
            monthlyExpense = monthlyExpense,
            currentInvestedCorpus = currentInvestedCorpus,
            monthlySavings = monthlySavings,
            safeWithdrawalRatePercent = safeWithdrawalRatePercent,
            inflationRatePercent = inflationRatePercent,
            preRetirementReturnPercent = preRetirementReturnPercent
        )
    }

    fun calculateLoanSwitch(
        outstandingPrincipal: Double,
        remainingTenureMonths: Int,
        currentRatePercent: Double,
        newRatePercent: Double,
        processingFeePercent: Double = 0.5,
        legalAndStampCharges: Double = 5000.0,
        foreclosureFeePercent: Double = 0.0,
        includeGstOnProcessingFee: Boolean = true
    ): LoanSwitchResult {
        return com.example.data.FinanceCalculators.calculateLoanSwitch(
            outstandingPrincipal = outstandingPrincipal,
            remainingTenureMonths = remainingTenureMonths,
            currentRatePercent = currentRatePercent,
            newRatePercent = newRatePercent,
            processingFeePercent = processingFeePercent,
            legalAndStampCharges = legalAndStampCharges,
            foreclosureFeePercent = foreclosureFeePercent,
            includeGstOnProcessingFee = includeGstOnProcessingFee
        )
    }
}


