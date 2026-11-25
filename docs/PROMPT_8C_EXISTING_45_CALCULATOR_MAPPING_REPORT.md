# Prompt 8C — Existing 45-Calculator Registry Verification & Six-Category Mapping Report

**Status:** Execution Verification Complete (**Zero Production Code Modified** / **Did Not Proceed to Prompt 8D**)  
**Verification Date:** 2026-11-25  

---

## 1. Files Inspected (Read-Only Audit)

- `app/src/main/java/com/example/model/CalculatorModels.kt`
- `app/src/main/java/com/example/model/ThematicCampaign.kt`
- `app/src/main/java/com/example/MainActivity.kt`
- `app/src/main/java/com/example/ui/screens/CalculatorDetailSheet.kt`
- `app/src/main/java/com/example/ui/screens/HomeScreen.kt`
- `app/src/main/java/com/example/ui/screens/CalculatorsScreen.kt`
- `app/src/main/java/com/example/ui/screens/SavedPlansView.kt`
- `app/src/main/java/com/example/ui/screens/HistoryScreen.kt`
- `app/src/main/java/com/example/ui/screens/CapitalGainsCalculatorView.kt`
- `app/src/main/java/com/example/ui/screens/IncomeTaxCalculatorView.kt`
- `app/src/main/java/com/example/ui/screens/FinancialGuidesScreen.kt`
- `app/src/main/java/com/example/ui/screens/CurrencyConverterView.kt`
- `app/src/main/java/com/example/ui/screens/SavingsGoalTrackerView.kt`
- `app/src/main/java/com/example/ui/screens/LumpsumCalculatorView.kt`
- `app/src/main/java/com/example/ui/screens/CtcInHandCalculatorView.kt`
- `app/src/main/java/com/example/ui/screens/FireEngineCalculatorView.kt`
- `app/src/main/java/com/example/ui/screens/GoldLoanCalculatorView.kt`
- `app/src/main/java/com/example/ui/screens/GoldJewelleryCalculatorView.kt`
- `app/src/main/java/com/example/ui/screens/StockAverageCalculatorView.kt`
- `app/src/main/java/com/example/ui/screens/StockProfitLossCalculatorView.kt`
- `app/src/main/java/com/example/ui/screens/StockBrokerageCalculatorView.kt`
- `app/src/main/java/com/example/ui/screens/GstCalculatorView.kt`
- `app/src/main/java/com/example/utils/FinancialCalculators.kt`
- `app/src/main/java/com/example/utils/FavoritesManager.kt`
- `app/src/main/java/com/example/utils/NexzyRemoteConfig.kt`
- `app/src/main/java/com/example/utils/TaxSlabConfig.kt`
- `app/src/main/java/com/example/utils/PdfGenerator.kt`
- `app/src/main/java/com/example/utils/WhatsAppShareHelper.kt`
- `app/src/main/java/com/example/domain/calculator/FinanceEngine.kt`
- `app/src/main/java/com/example/domain/calculator/IncomeTaxEngine.kt`
- `app/src/main/java/com/example/domain/calculator/UnifiedCapitalGainsEngine.kt`
- `app/src/test/java/com/example/IncomeTaxEngineTest.kt`
- `app/src/test/java/com/example/IncomeTaxUiAndPdfTest.kt`
- `app/src/test/java/com/example/ProductRestructuringTest.kt`
- `app/src/test/java/com/example/PostRestructuringQaVerificationTest.kt`

---

## 2. Verified Registry Counts & Containment Audit

| Metric | Verified Source Count | Source Reference |
|---|---:|---|
| Registered `CalculatorType` enum entries | **45** | `CalculatorModels.kt:141-630` |
| Release-enabled (`isReleaseEnabled = true`) | **45** (`0` disabled) | `CalculatorModels.kt:137, 193, 685-686` |
| Grid calculators (`isGridCalculator = true`) | **32** (includes `INCOME_TAX`) | `CalculatorModels.kt:192, 681-690` |
| Non-grid / consolidated entries (`isGridCalculator = false`) | **13** | `CalculatorModels.kt:159, 181, 226, 236, 246, 268, 290, 365, 375, 429, 440, 484, 550` |

### Consolidated & Dedicated UI Routing Observations
1. **Top-Level Dedicated Screens (`MainActivity.kt:274-279, 302-307`):**
   - `SIP` opens `AppNavTab.SIP_CALC` (`SipCalculatorScreen`), `FIRE_ENGINE` opens `AppNavTab.FIRE_CALC` (`FireCalculatorScreen`), and `HOME_LOAN_EMI` opens `AppNavTab.LOAN_EMI` (`LoanEmiCalculatorScreen`).
   - All other enabled calculators open inside `CalculatorDetailSheet` (`MainActivity.kt:306, 751-758`).
2. **Sheet Consolidation (`CalculatorModels.kt:660-675`, `CalculatorDetailSheet.kt:215-263`):**
   - `SIP`, `CROREPATI_SIP`, `STEP_UP_SIP`, and `ONE_CRORE_GOAL` route to `SipCalculatorView()` (`CalculatorDetailSheet.kt:216-219`), while standalone composables exist in the same file (`StepUpSipCalculatorView` at `line 396`, `OneCroreGoalCalculatorView` at `line 1818`, `CrorepatiSipCalculatorView` at `line 2173`) alongside domain formulas in `FinancialCalculators.kt`.
   - `CAPITAL_GAINS` and `CRYPTO_TAX` both route to `CapitalGainsCalculatorView()` (`lines 225-226`; `"Crypto (VDA)"` is tab `2` at `CapitalGainsCalculatorView.kt:145-171`), bypassing standalone `CryptoTaxCalculatorView()` (`line 602`).
   - `PERSONAL_LOAN`, `CAR_LOAN`, `HOME_LOAN_EMI`, and `LOAN_PREPAYMENT` route to `HomeLoanEmiCalculatorView()` (`lines 227-230`), bypassing standalone `PersonalLoanCalculatorView()` (`line 675`), `CarLoanCalculatorView()` (`line 781`), and `LoanPrepaymentCalculatorView()` (`line 1535`).
   - `RULE_OF_72_114` -> `LumpsumCalculatorView()` (`lines 232-233`), `RD` -> `FdCalculatorView()` (`lines 237-238`), `FIRE_ENGINE` -> `RetirementCalculatorView()` (`lines 240-241`), and `SALARY_HIKE` -> `CtcInHandCalculatorView()` (`lines 242-243`; standalone `SalaryHikeCalculatorView` at `line 1334`).

---

## 3. Complete 45-Calculator Registry Inventory & Six-Category Mapping

**Approved Category Order:**
1. **GenZ Finance** (8 calculators)
2. **Loans & EMI** (8 calculators)
3. **SIP & Mutual Funds** (10 calculators)
4. **Tax & Salary** (9 calculators)
5. **Retirement & Insurance** (7 calculators)
6. **Business & GST** (3 calculators)

| # | Exact `CalculatorType` (`enum` / `.id`) | Existing Display Name (`title` / `shortName`) | `isReleaseEnabled` | `isGridCalculator` | Existing Implementation (Formula & UI) | Existing Categories (`category` / `homeCategory` / `toolsGroup`) | Proposed Category |
|---:|---|---|---:|---:|---|---|---|
| 1 | `ONE_CRORE_GOAL` / `one_crore` | Goals / ₹1 Cr Goal | `true` | `false` | `FinancialCalculators.calculateOneCroreGoal`; `CalculatorDetailSheet` -> `SipCalculatorView` (`OneCroreGoalCalculatorView` at `1818`) | `CAREER_GOALS` / `INVESTING_WEALTH` / `RETIREMENT_PLANNING` | **1. GenZ Finance** |
| 2 | `CROREPATI_SIP` / `crorepati_sip` | SIP Goal / SIP Goal | `true` | `false` | `FinancialCalculators.calculateCrorepatiSip`; `CalculatorDetailSheet` -> `SipCalculatorView` (`CrorepatiSipCalculatorView` at `2173`) | `INVESTING` / `INVESTING_WEALTH` / `INVEST_GROW` | **1. GenZ Finance** |
| 3 | `SAVINGS_GOAL_TRACKER` / `savings_goal_tracker` | Goals / Goal Tracker | `true` | `true` | `SavingsGoalManager` + `AppDatabase.savingsGoalDao`; `SavingsGoalTrackerView` | `CAREER_GOALS` / `INVESTING_WEALTH` / `RETIREMENT_PLANNING` | **1. GenZ Finance** |
| 4 | `HEALTH_SCORE` / `health_score` | Money Score / Money Score | `true` | `true` | `FinancialCalculators.calculateFinancialHealthScore`; `FinancialHealthScoreAuditView` (`1982`) | `CAREER_GOALS` / `MORE_TOOLS` / `RETIREMENT_PLANNING` | **1. GenZ Finance** |
| 5 | `RULE_OF_72_114` / `rule_72_114` | Double Money / Double Money | `true` | `false` | `FinancialCalculators.calculateRule72` / `FinanceEngine.calculateDoublingTime`; `CalculatorDetailSheet` -> `LumpsumCalculatorView` (`Rule72CalculatorView` at `988`) | `INVESTING` / `INVESTING_WEALTH` / `INVEST_GROW` | **1. GenZ Finance** |
| 6 | `CURRENCY_CONVERTER` / `currency_converter` | Forex / Forex | `true` | `true` | `FinancialCalculators.calculateTripBudget` & `calculateGlobalInvestment` + cached FX rates; `CurrencyConverterView` | `INVESTING` / `EVERYDAY_TOOLS` / `GOLD_OTHER` | **1. GenZ Finance** |
| 7 | `RENT_VS_BUY` / `rent_vs_buy` | Rent or Buy? / Rent vs Buy | `true` | `true` | `FinancialCalculators.calculateRentVsBuy`; `RentVsBuyCalculatorView` (`898`) | `CAREER_GOALS` / `MORE_TOOLS` / `GOLD_OTHER` | **1. GenZ Finance** |
| 8 | `SAVED_PLANS` / `saved_plans` | Saved Plans / Saved Plans | `true` | `false` | `SavedCalculationPlanRepository` + `AppDatabase.savedCalculationPlanDao`; `SavedPlansView` | `CAREER_GOALS` / `MORE_TOOLS` / `RETIREMENT_PLANNING` | **1. GenZ Finance** |
| 9 | `HOME_LOAN_EMI` / `home_loan_emi` | Loan EMI / Loan EMI | `true` | `true` | `FinancialCalculators.calculateHomeLoanEmi` / `UnifiedEmiEngine`; `LoanEmiCalculatorScreen` / `HomeLoanEmiCalculatorView` (`1406`) | `LOANS_TAX` / `LOANS_EMI` / `LOANS_CREDIT` | **2. Loans & EMI** |
| 10 | `PERSONAL_LOAN` / `personal_loan` | Personal Loan / Personal Loan | `true` | `false` | `FinancialCalculators.calculatePersonalLoan`; `CalculatorDetailSheet` -> `HomeLoanEmiCalculatorView` (`PersonalLoanCalculatorView` at `675`) | `LOANS_TAX` / `LOANS_EMI` / `LOANS_CREDIT` | **2. Loans & EMI** |
| 11 | `CAR_LOAN` / `car_loan` | Car Loan / Car Loan | `true` | `false` | `FinancialCalculators.calculateCarLoan`; `CalculatorDetailSheet` -> `HomeLoanEmiCalculatorView` (`CarLoanCalculatorView` at `781`) | `LOANS_TAX` / `LOANS_EMI` / `LOANS_CREDIT` | **2. Loans & EMI** |
| 12 | `LOAN_PREPAYMENT` / `loan_prepayment` | Prepay Saver / Prepay Saver | `true` | `false` | `FinancialCalculators.calculatePrepayment` / `UnifiedEmiEngine.calculatePrepayment`; `CalculatorDetailSheet` -> `HomeLoanEmiCalculatorView` (`LoanPrepaymentCalculatorView` at `1535`) | `LOANS_TAX` / `LOANS_EMI` / `LOANS_CREDIT` | **2. Loans & EMI** |
| 13 | `LOAN_SWITCH` / `loan_switch` | Switch & Save / Loan Switch | `true` | `true` | `FinancialCalculators.calculateLoanSwitch`; `LoanSwitchCalculatorView` | `LOANS_TAX` / `LOANS_EMI` / `LOANS_CREDIT` | **2. Loans & EMI** |
| 14 | `DEBT_AVALANCHE_SNOWBALL` / `debt_avalanche_snowball` | Debt Free / Debt Snowball | `true` | `true` | `DebtPayoffEngine`; `DebtPayoffCalculatorView` | `LOANS_TAX` / `LOANS_EMI` / `LOANS_CREDIT` | **2. Loans & EMI** |
| 15 | `GOLD_LOAN` / `gold_loan` | Gold Loan / Gold Loan | `true` | `true` | `GoldLoanCalculator` (RBI 75% LTV & EMI); `GoldLoanCalculatorView` | `GOLD` / `LOANS_EMI` / `LOANS_CREDIT` | **2. Loans & EMI** |
| 16 | `EMI_REMINDER` / `emi_reminder` | EMI Reminder / EMI Reminder | `true` | `false` | `EmiReminderManager` + WorkManager/Alarms; `EmiReminderView` | `LOANS_TAX` / `LOANS_EMI` / `LOANS_CREDIT` | **2. Loans & EMI** |
| 17 | `SIP` / `sip` | SIP / SIP | `true` | `true` | `FinancialCalculators.calculateSip` / `FinanceEngine.calculateSip`; `SipCalculatorScreen` / `SipCalculatorView` (`304`) | `INVESTING` / `INVESTING_WEALTH` / `INVEST_GROW` | **3. SIP & Mutual Funds** |
| 18 | `STEP_UP_SIP` / `step_up_sip` | Step-Up SIP / Step-Up SIP | `true` | `false` | `FinancialCalculators.calculateStepUpSip` / `FinanceEngine.calculateStepUpSip`; `CalculatorDetailSheet` -> `SipCalculatorView` (`StepUpSipCalculatorView` at `396`) | `INVESTING` / `INVESTING_WEALTH` / `INVEST_GROW` | **3. SIP & Mutual Funds** |
| 19 | `SWP` / `swp` | SWP / SWP | `true` | `true` | `FinancialCalculators.calculateSwp`; `SwpCalculatorView` (`2370`) | `INVESTING` / `INVESTING_WEALTH` / `INVEST_GROW` | **3. SIP & Mutual Funds** |
| 20 | `LUMPSUM` / `lumpsum` | Lumpsum / Lumpsum | `true` | `true` | `LumpsumDomainCalculator.calculate` + `FinancialCalculators.calculateCompoundInterest`; `LumpsumCalculatorView` | `INVESTING` / `INVESTING_WEALTH` / `INVEST_GROW` | **3. SIP & Mutual Funds** |
| 21 | `CAGR` / `cagr` | CAGR / CAGR | `true` | `true` | `FinancialCalculators.calculateCagr`; `CagrCalculatorView` (`1252`) | `INVESTING` / `INVESTING_WEALTH` / `INVEST_GROW` | **3. SIP & Mutual Funds** |
| 22 | `FD` / `fd` | Bank Deposits / FD Deposit | `true` | `true` | `FinancialCalculators.calculateFd` / `FinanceEngine.calculateFd`; `FdCalculatorView` (`1608`) | `INVESTING` / `SAVINGS_DEPOSITS` / `INVEST_GROW` | **3. SIP & Mutual Funds** |
| 23 | `RD` / `rd` | RD / RD Deposit | `true` | `false` | `RdDomainCalculator.calculate` / `FinanceEngine.calculateRd`; `FdCalculatorView` (tab 1) -> `RdCalculatorView` | `INVESTING` / `SAVINGS_DEPOSITS` / `INVEST_GROW` | **3. SIP & Mutual Funds** |
| 24 | `STOCK_AVERAGE` / `stock_average` | Stock Average / Stock Average | `true` | `true` | `StockAverageCalculator`; `StockAverageCalculatorView` | `INVESTING` / `STOCKS_TRADING` / `INVEST_GROW` | **3. SIP & Mutual Funds** |
| 25 | `STOCK_PROFIT_LOSS` / `stock_profit_loss` | Stock P&L / Stock P&L | `true` | `true` | `StockProfitLossCalculator`; `StockProfitLossCalculatorView` | `INVESTING` / `STOCKS_TRADING` / `INVEST_GROW` | **3. SIP & Mutual Funds** |
| 26 | `DIVIDEND_INCOME` / `dividend_income` | Dividend Yield / Dividends | `true` | `true` | `DividendIncomeCalculator`; `DividendIncomeCalculatorView` | `INVESTING` / `STOCKS_TRADING` / `INVEST_GROW` | **3. SIP & Mutual Funds** |
| 27 | `INCOME_TAX` / `income_tax` | Income Tax / Income Tax | `true` | `true` | `IncomeTaxEngine.calculate` (FY 2026-27); `IncomeTaxCalculatorView` | `LOANS_TAX` / `TAX_GST_SALARY` / `SALARY_TAX` | **4. Tax & Salary** |
| 28 | `HRA` / `hra` | HRA / HRA | `true` | `true` | `FinancialCalculators.calculateHra` / `FinanceEngine.calculateHra`; `HraCalculatorView` (`494`) | `LOANS_TAX` / `TAX_GST_SALARY` / `SALARY_TAX` | **4. Tax & Salary** |
| 29 | `CAPITAL_GAINS` / `capital_gains` | Cap Gains / Cap Gains | `true` | `true` | `FinancialCalculators.calculateCapitalGainsFY2025` + loss set-off; `CapitalGainsCalculatorView` | `LOANS_TAX` / `TAX_GST_SALARY` / `SALARY_TAX` | **4. Tax & Salary** |
| 30 | `CRYPTO_TAX` / `crypto_tax` | Crypto Tax / Crypto Tax | `true` | `false` | `FinancialCalculators.calculateCryptoTax` -> `UnifiedCapitalGainsEngine.calculateCrypto` (Sec 115BBH/194S only); `CalculatorDetailSheet` -> `CapitalGainsCalculatorView` (`CryptoTaxCalculatorView` at `602`) | `LOANS_TAX` / `TAX_GST_SALARY` / `SALARY_TAX` | **4. Tax & Salary** |
| 31 | `CTC_INHAND` / `ctc_inhand` | In-Hand Salary / In-Hand Pay | `true` | `true` | `CtcInHandDomainCalculator.calculate`; `CtcInHandCalculatorView` | `CAREER_GOALS` / `TAX_GST_SALARY` / `SALARY_TAX` | **4. Tax & Salary** |
| 32 | `SALARY_HIKE` / `salary_hike` | Salary Hike / Salary Hike | `true` | `false` | `FinancialCalculators.calculateSalaryHike` / `FinanceEngine.calculateSalaryHike`; `CalculatorDetailSheet` -> `CtcInHandCalculatorView` (`SalaryHikeCalculatorView` at `1334`) | `CAREER_GOALS` / `TAX_GST_SALARY` / `SALARY_TAX` | **4. Tax & Salary** |
| 33 | `JOB_OFFER_COMPARE` / `job_compare` | Compare Offers / Compare Offers | `true` | `true` | `FinancialCalculators.calculateJobOfferComparison`; `JobOfferCompareCalculatorView` (`1889`) | `CAREER_GOALS` / `TAX_GST_SALARY` / `SALARY_TAX` | **4. Tax & Salary** |
| 34 | `GRATUITY` / `gratuity` | Gratuity / Gratuity | `true` | `true` | `GratuityDomainCalculator.calculate`; `GratuityCalculatorView` | `CAREER_GOALS` / `TAX_GST_SALARY` / `SALARY_TAX` | **4. Tax & Salary** |
| 35 | `BONUS` / `bonus` | Bonus / Bonus | `true` | `true` | `BonusDomainCalculator` (Statutory Code on Wages + Performance); `BonusCalculatorView` | `CAREER_GOALS` / `TAX_GST_SALARY` / `SALARY_TAX` | **4. Tax & Salary** |
| 36 | `RETIREMENT` / `retirement` | Retire / Retirement | `true` | `true` | `FinancialCalculators.calculateRetirement`; `RetirementCalculatorView` (`1810`) -> `RetirementPlanningCalculatorView` | `CAREER_GOALS` / `INVESTING_WEALTH` / `RETIREMENT_PLANNING` | **5. Retirement & Insurance** |
| 37 | `FIRE_ENGINE` / `fire_engine` | FIRE Engine / FIRE Number | `true` | `false` | `FinancialCalculators.calculateFireEngine` / `data.FinanceCalculators.calculateFireEngine`; `FireCalculatorScreen` / `FireEngineCalculatorView` (`CalculatorDetailSheet` routes to `RetirementCalculatorView` at `241`) | `CAREER_GOALS` / `INVESTING_WEALTH` / `RETIREMENT_PLANNING` | **5. Retirement & Insurance** |
| 38 | `NPS` / `nps` | NPS / NPS | `true` | `true` | `FinancialCalculators.calculateNps`; `NpsCalculatorView` (`1051`) | `INVESTING` / `SAVINGS_DEPOSITS` / `RETIREMENT_PLANNING` | **5. Retirement & Insurance** |
| 39 | `NPS_VATSALYA` / `nps_vatsalya` | NPS Vatsalya / NPS Vatsalya | `true` | `true` | `NpsVatsalyaDomainCalculator.calculate`; `NpsVatsalyaCalculatorView` | `INVESTING` / `SAVINGS_DEPOSITS` / `RETIREMENT_PLANNING` | **5. Retirement & Insurance** |
| 40 | `EPF` / `epf` | EPF / EPF | `true` | `true` | `FinancialCalculators.calculateEpf`; `EpfCalculatorView` (`1152`) | `INVESTING` / `TAX_GST_SALARY` / `SALARY_TAX` | **5. Retirement & Insurance** |
| 41 | `PPF` / `ppf` | PPF / PPF | `true` | `true` | `FinancialCalculators.calculatePpf`; `PpfCalculatorView` (`1738`) | `INVESTING` / `SAVINGS_DEPOSITS` / `INVEST_GROW` | **5. Retirement & Insurance** |
| 42 | `SSY` / `ssy` | Sukanya (SSY) / Sukanya SSY | `true` | `true` | `SsyDomainCalculator.calculate`; `SsyCalculatorView` | `INVESTING` / `SAVINGS_DEPOSITS` / `INVEST_GROW` | **5. Retirement & Insurance** |
| 43 | `GST` / `gst` | GST / GST | `true` | `true` | `FinancialCalculators.calculateGst` / `FinanceEngine.calculateGst`; `GstCalculatorView` | `LOANS_TAX` / `TAX_GST_SALARY` / `SALARY_TAX` | **6. Business & GST** |
| 44 | `GOLD_JEWELLERY` / `gold_jewellery` | Jewellery Cost / Jewellery Cost | `true` | `true` | `GoldRateAndJewelleryCalculator`; `GoldJewelleryCalculatorView` | `GOLD` / `EVERYDAY_TOOLS` / `GOLD_OTHER` | **6. Business & GST** |
| 45 | `STOCK_BROKERAGE` / `stock_brokerage` | Brokerage / Brokerage | `true` | `true` | `StockBrokerageCalculator`; `StockBrokerageCalculatorView` | `INVESTING` / `STOCKS_TRADING` / `INVEST_GROW` | **6. Business & GST** |

---

## 4. Six-Category Summary, GenZ Finance Mapping & ₹1 Crore Goal ID

| Approved Category (Order) | Count | Mapped `CalculatorType` Enum IDs |
|---|---:|---|
| **1. GenZ Finance** | **8** | `ONE_CRORE_GOAL`, `CROREPATI_SIP`, `SAVINGS_GOAL_TRACKER`, `HEALTH_SCORE`, `RULE_OF_72_114`, `CURRENCY_CONVERTER`, `RENT_VS_BUY`, `SAVED_PLANS` |
| **2. Loans & EMI** | **8** | `HOME_LOAN_EMI`, `PERSONAL_LOAN`, `CAR_LOAN`, `LOAN_PREPAYMENT`, `LOAN_SWITCH`, `DEBT_AVALANCHE_SNOWBALL`, `GOLD_LOAN`, `EMI_REMINDER` |
| **3. SIP & Mutual Funds** | **10** | `SIP`, `STEP_UP_SIP`, `SWP`, `LUMPSUM`, `CAGR`, `FD`, `RD`, `STOCK_AVERAGE`, `STOCK_PROFIT_LOSS`, `DIVIDEND_INCOME` |
| **4. Tax & Salary** | **9** | `INCOME_TAX`, `HRA`, `CAPITAL_GAINS`, `CRYPTO_TAX`, `CTC_INHAND`, `SALARY_HIKE`, `JOB_OFFER_COMPARE`, `GRATUITY`, `BONUS` |
| **5. Retirement & Insurance** | **7** | `RETIREMENT`, `FIRE_ENGINE`, `NPS`, `NPS_VATSALYA`, `EPF`, `PPF`, `SSY` |
| **6. Business & GST** | **3** | `GST`, `GOLD_JEWELLERY`, `STOCK_BROKERAGE` |
| **Total** | **45** | **100% of registered `CalculatorType` entries accounted for** |

- **Verified ₹1 Crore Goal Calculator ID:** `CalculatorType.ONE_CRORE_GOAL` with persistent string ID `.id = "one_crore"` (`CalculatorModels.kt:358-368`). Mapped under **1. GenZ Finance**. Its backing formula `FinancialCalculators.calculateOneCroreGoal` (`FinancialCalculators.kt:767-791`) and standalone composable `OneCroreGoalCalculatorView` (`CalculatorDetailSheet.kt:1818-1883`) exist; `CalculatorDetailSheet` currently consolidates it into `SipCalculatorView()` (`line 219`).

---

## 5. Unsupported / Scope-Limited Concepts Verified

1. **Rejected `50/30/20` Calculator:** **Confirmed ABSENT** from `CalculatorType`. The only codebase reference is the educational article `FinancialGuideArticle(id = "50_30_20_rule")` in `FinancialGuidesScreen.kt:99`. Not added and excluded from all category mappings.
2. **`CRYPTO_TAX` vs. General Crypto P&L:** `CalculatorType.CRYPTO_TAX` (`.id = "crypto_tax"`, `CalculatorModels.kt:219-229`) implements **only** Indian VDA tax calculation under **Section 115BBH (flat 30% tax on `max(0, sellValue - buyCost)` + 4% cess) and Section 194S (1% TDS)** via `UnifiedCapitalGainsEngine.calculateCrypto` (`lines 125-149`). NexzyMoney has **no** general Crypto Spot Portfolio tracker, multi-lot trade P&L calculator, exchange/gas fee ledger, or loss set-off simulator.
3. **Zero Invented Calculators:** No new `CalculatorType` IDs, outside calculators (e.g., standalone Insurance premium, 50/30/20, Crypto portfolio P&L), or speculative capabilities were added.

---

## 6. Duplicate, Deletion & Persistence Compatibility Checks

- **Unique Enum & String IDs:** All **45** enum constants and all **45** `.id` strings in `CalculatorModels.kt:141-630` are strictly unique (`0` duplicates, `0` deletions, `0` renames).
- **Favorites (`FavoritesManager.kt`):** Uses persistent `.id` strings in `favorite_calculator_ids` (`DEFAULT_FAVORITES` = `"sip"`, `"income_tax"`, `"hra"`, `"home_loan_emi"`). Preserved untouched.
- **Saved Plans (`SavedPlansView.kt:641-662`):** `resolveSavedPlanCalculator(planType)` resolves by enum `.name` and `.id`. Preserved untouched.
- **History (`HistoryScreen.kt:561-568`, `CalculatorModels.kt:677-679`):** `resolveHistoryCalculator` and `fromLegacyId` resolve by `.id`, formatted `.title`, and `.name`. Preserved untouched.
- **Deep Links (`MainActivity.kt:260-282`, `CalculatorModels.kt:725-734`):** `CalculatorType.resolveEnabledById` resolves `"reminders"`, `"emi_reminder"`, and any release-enabled `.id` or `.name`. Preserved untouched.

---

## 7. Income Tax Release Gate Audit & Live Build/Test Verification

### Live Command Executed
```bash
gradle --no-daemon :app:testDebugUnitTest --tests "com.example.IncomeTax*" --tests "com.example.ProductRestructuringTest" --tests "com.example.PostRestructuringQaVerificationTest"
```

### Live Execution Result: **BUILD FAILED at `:app:compileDebugKotlin`**
- Unit tests could **not** execute on the current workspace snapshot because `:app:compileDebugKotlin` failed with Kotlin overload errors outside Prompt 8C:
  - `app/src/main/java/com/example/utils/WhatsAppShareHelper.kt:135-345`: 4 duplicate copies of `shareCalculationToEmail(...)` and `shareTextViaEmail(...)` causing `Conflicting overloads`.
  - `app/src/main/java/com/example/ui/components/FinancialResultActionsRow.kt:142`: `Overload resolution ambiguity` calling `WhatsAppShareHelper.shareCalculationToEmail`.
- Per the strict Prompt 8C rule (**"Do not modify production code"**), neither `WhatsAppShareHelper.kt` nor `FinancialResultActionsRow.kt` was edited.

### Source-Level Income Tax Release Gate Assessment
1. **Flag Enabled Without Gate Alignment:** `CalculatorType.INCOME_TAX.isReleaseEnabled` is `true` (`CalculatorModels.kt:193`), **directly conflicting with** `PostRestructuringQaVerificationTest.kt:146-155` (`deep links open Reminders, enabled calculators, and safely block disabled Income Tax`), which asserts `NexzyMoneyApp(initialCalculatorId = "income_tax")` remains on `home_screen`.
2. **Remote Config & PDF Fixes Observed on Disk:**
   - `NexzyRemoteConfig.kt:422-423` now includes `'$fy'` in the validation notice (`"Tax config financial_year='$fy' does not match active..."`), matching `IncomeTaxEngineTest.kt:320` (`contains("2024-25")`).
   - `PdfGenerator.kt:189-190, 550-552` now closes `PdfDocument` in a `finally` block.
3. **Remaining Robolectric Test Risk Observed on Disk (`IncomeTaxUiAndPdfTest.kt`):**
   - `IncomeTaxUiAndPdfTest.kt:59` (`standard_calculator_result_card`) and `line 109` (`income_tax_validation_error`) call `.assertIsDisplayed()` without `.performScrollTo()` inside scrollable containers (`CalculatorDetailSheet` / `IncomeTaxCalculatorView`).
   - `IncomeTaxUiAndPdfTest.kt:127-131` invokes `PdfGenerator.generatePdf` under Robolectric `@Config(sdk = [36])` without a `ShadowPdfDocument` configuration or test verification under the current build.
4. **Gate Verdict:** Income Tax release gates are **NOT satisfied / NOT verified passing** on the current codebase.

---

## 8. Confirmation

- **No production code was modified** during this Prompt 8C verification pass (`app/src/main/...` untouched by this task; only `/docs/PROMPT_8C_EXISTING_45_CALCULATOR_MAPPING_REPORT.md` was updated).
- **Prompt 8D was NOT started.**
