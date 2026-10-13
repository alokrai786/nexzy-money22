# NexzyMoney — Comprehensive QA Feature Inventory

**Project Identity:** NexzyMoney — Personal Finance & Wealth Management Platform  
**Target Platform:** Android (Native Jetpack Compose) & Web Showcase (https://nexzy.online)  
**Package Namespace:** `com.example` (Application ID: `com.aistudio.nexzymoney.vpxqra`)  
**Audit Date:** 2026-10-11  
**Build System:** Gradle Kotlin DSL (`build.gradle.kts`), AGP 8.x+, Kotlin 2.0+ (Jetpack Compose)  
**Java / SDK Targets:** Java 11 / Target SDK 36 / Minimum SDK 24  

---

## 1. Architecture, Framework & Dependency Overview

| Layer | Technology / Library | Version / Details | Purpose |
| :--- | :--- | :--- | :--- |
| **Language** | Kotlin | Standard library (`libs.kotlin.*`) | 100% Kotlin codebase |
| **UI Framework** | Jetpack Compose | Material 3 (`libs.androidx.compose.material3`) | Declarative dark fintech UI |
| **Build Tool** | Gradle (Kotlin DSL) | 8.x / Version Catalog (`gradle/libs.versions.toml`) | Dependency management & compilation |
| **Asynchronous Engine** | Kotlin Coroutines & Flow | `Dispatchers.IO`, `StateFlow`, `LaunchedEffect` | Reactive state & background I/O |
| **Local Persistence** | Android `SharedPreferences` | Private mode (`MODE_PRIVATE`) JSON serialized | Favorites, Savings Goals, EMI Reminders |
| **PDF Generation** | Android `PdfDocument` | Native A4 PostScript Canvas, Vector styling | Dark-themed PDF executive summary |
| **File Sharing** | Android `FileProvider` | `androidx.core.content.FileProvider` (`cacheDir/reports`) | Secure sandboxed PDF sharing via `ACTION_SEND` |
| **Scheduling** | `AlarmManager` & `BroadcastReceiver` | `setAndAllowWhileIdle`, `RTC_WAKEUP` | Automated EMI payment alert dispatching |
| **Notifications** | `NotificationCompat` & `NotificationManager` | Notification Channel (`POST_NOTIFICATIONS`) | High-priority interactive loan payment notifications |
| **Networking & AI** | `OkHttpClient` & Google Gemini REST API | `generativelanguage.googleapis.com` | Gemini 3.5 Flash chat advisor with offline fallback |
| **Testing** | JUnit 4, Robolectric 4.x | Local JVM testing (`@Config(sdk = [36])`) | Fast local CUJs and financial mathematical validation |

---

## 2. Application Entry Points & Navigation Architecture

| Component | Source File | Routing / Entry Point | Description |
| :--- | :--- | :--- | :--- |
| **Activity Entry Point** | `MainActivity.kt` | `MainActivity.onCreate()` | Sets edge-to-edge window insets, loads `NexzyMoneyTheme`, hosts `NexzyMoneyApp()` |
| **Top Navigation Bar** | `TopNavBar.kt` | `NexzyMoneyApp` TopBar slot | Brand header ("NexzyMoney"), quick tab switcher, explore button |
| **Bottom Navigation Bar** | `MainActivity.kt` | `NexzyMoneyApp` BottomBar slot | 5 primary tabs: `HOME`, `SIP_CALC`, `CALCULATORS`, `AI_ADVISOR`, `GUIDES` |
| **System Back Handling** | `MainActivity.kt` | `BackHandler(enabled = ...)` | Intercepts back gestures: dismisses active modal sheets first, then routes to `HOME` |
| **Notification Deep-Link** | `MainActivity.kt` | `intent.getStringExtra("OPEN_CALCULATOR_ID")` | Direct routing to EMI Reminder & Calendar if launched from system notification |
| **Calculator Modal Router** | `CalculatorDetailSheet.kt` | `activeCalculator` state | Full-screen interactive sheet hosting all 27 financial calculators |
| **Comparison Modal Sheet**| `SideBySideComparisonSheet.kt` | `showComparisonSheet` in `CalculatorsScreen` | Compares 2 loans or 2 investment portfolios side-by-side |
| **Report Download Dialog**| `DownloadReportDialog.kt` | Triggered from calculator download buttons | Captures email & mobile, executes validation, initiates PDF generation |

---

## 3. Complete Financial Calculator & Tools Inventory

NexzyMoney features **27 registered calculation engines and tools**, organized across 4 primary domains:

### Category A: Investing & Wealth Planning
1. **SIP Calculator (`CalculatorType.SIP`)**
   - *Source File:* `FinancialCalculators.kt` (`calculateSip`, `generateSipGrowthSchedule`), `SipCalculatorScreen.kt`, `CalculatorDetailSheet.kt`
   - *Formula Convention:* Annuity Due (`* (1 + i)`), monthly compounding; calculates invested amount, estimated returns, total maturity.
   - *Visuals:* Interactive sliders, Recharts-style area & bar charts, milestone callouts, PDF export.

2. **"Crorepati" SIP Calculator (`CalculatorType.CROREPATI_SIP`)**
   - *Source File:* `FinancialCalculators.kt` (`calculateCrorepatiSip`, `generateCrorepatiSchedule`), `CalculatorDetailSheet.kt`
   - *Formula Convention:* Milestone compounding to reach ₹1 Cr to ₹10 Cr wealth targets; calculates required SIP and annual step-up acceleration.

3. **SWP — Systematic Withdrawal Plan (`CalculatorType.SWP`)**
   - *Source File:* `FinancialCalculators.kt` (`calculateSwp`, `generateSwpSchedule`), `CalculatorDetailSheet.kt`
   - *Formula Convention:* Monthly compounding balance decrement; simulates capital preservation, sustainable withdrawals, or premature depletion year.

4. **Step-Up SIP Calculator (`CalculatorType.STEP_UP_SIP`)**
   - *Source File:* `FinancialCalculators.kt` (`calculateStepUpSip`, `generateStepUpSipGrowthSchedule`), `CalculatorDetailSheet.kt`
   - *Formula Convention:* Annual percentage step-up in monthly contribution; simulates career salary growth and compounding leverage.

5. **Rule of 72 / 114 / 144 (`CalculatorType.RULE_OF_72_114`)**
   - *Source File:* `FinancialCalculators.kt` (`calculateRule72`), `CalculatorDetailSheet.kt`
   - *Formula Convention:* Quick mathematical approximation of years required to double (72/r), triple (114/r), or quadruple (144/r) capital.

6. **NPS — National Pension System (`CalculatorType.NPS`)**
   - *Source File:* `FinancialCalculators.kt` (`calculateNps`, `generateNpsGrowthSchedule`), `CalculatorDetailSheet.kt`
   - *Formula Convention:* Compounding up to retirement age (60); calculates 60% tax-free lumpsum corpus and 40% mandatory annuity pension (PFRDA rules).

7. **EPF — Employee Provident Fund (`CalculatorType.EPF`)**
   - *Source File:* `FinancialCalculators.kt` (`calculateEpf`, `generateEpfGrowthSchedule`), `CalculatorDetailSheet.kt`
   - *Formula Convention:* 12% employee + 3.67% employer EPF contribution + 8.33% EPS cap; compounding at statutory 8.25% p.a.

8. **CAGR Calculator (`CalculatorType.CAGR`)**
   - *Source File:* `FinancialCalculators.kt` (`calculateCagr`), `CalculatorDetailSheet.kt`
   - *Formula Convention:* `(Final / Initial)^(1 / Years) - 1`, wealth multiplier, absolute percentage return.

9. **Fixed Deposit — FD Calculator (`CalculatorType.FD`)**
   - *Source File:* `FinancialCalculators.kt` (`calculateFd`, `generateFdGrowthSchedule`), `CalculatorDetailSheet.kt`
   - *Formula Convention:* Quarterly compounding standard (`n = 4.0`), RBI banking convention.

10. **PPF — Public Provident Fund (`CalculatorType.PPF`)**
    - *Source File:* `FinancialCalculators.kt` (`calculatePpf`, `generatePpfGrowthSchedule`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Annual compounding at statutory 7.1% p.a., 15-year statutory lock-in, tax-exempt under EEE status.

11. **Global Currency to INR Converter & Travel Forex (`CalculatorType.CURRENCY_CONVERTER`)**
    - *Source File:* `CurrencyModels.kt`, `CurrencyConverterView.kt`, `FinancialCalculators.kt` (`calculateTripBudget`, `calculateGlobalInvestment`)
    - *Features:* Real-time exchange rate math for 6 global currencies (USD, EUR, GBP, AED, SGD, JPY), manual rate override, fee calculator (3.5% bank markup + 18% GST), International Trip Budget breakdown, US stock investing projections.

---

### Category B: Loans, Debt & Taxation
12. **Home Loan EMI Calculator (`CalculatorType.HOME_LOAN_EMI`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateHomeLoanEmi`, `generateAmortizationSchedule`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Reducing balance monthly compounding EMI formula; produces full yearly principal vs interest amortization schedule.

13. **Personal Loan EMI Calculator (`CalculatorType.PERSONAL_LOAN`)**
    - *Source File:* `FinancialCalculators.kt` (`calculatePersonalLoan`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Short-to-medium term unsecured loan EMI and total interest burden calculation.

14. **Car Loan Calculator (`CalculatorType.CAR_LOAN`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateCarLoan`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Auto-loan financing math, monthly EMI, total cost of vehicle ownership.

15. **Loan Prepayment & Tenure Reducer (`CalculatorType.LOAN_PREPAYMENT`)**
    - *Source File:* `FinancialCalculators.kt` (`calculatePrepayment`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Monthly recurring or lump sum extra principal prepayment; calculates saved interest (in Lakhs) and reduced months.

16. **EMI Payment Reminder & Interactive Calendar (`CalculatorType.EMI_REMINDER`)**
    - *Source File:* `EmiReminderModels.kt`, `EmiReminderManager.kt`, `EmiReminderNotificationHelper.kt`, `EmiReminderReceiver.kt`, `EmiReminderView.kt`
    - *Features:* Automated scheduling via Android `AlarmManager`, monthly calendar grid displaying due dates, paid status tracking, auto-debit vs manual markers, debt health advisory (EMI-to-income ratio).

17. **Income Tax Calculator — FY 2024-25 & 2025-26 (`CalculatorType.INCOME_TAX`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateIncomeTax`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Budget 2024 New Regime (₹75k standard deduction, 0-3L, 3-7L @5%, 7-10L @10%, 10-12L @15%, 12-15L @20%, >15L @30%; Section 87A rebate up to ₹7L taxable income) vs Old Regime (80C, 80D, HRA, NPS, ₹50k std deduction).

18. **HRA Exemption Calculator (`CalculatorType.HRA`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateHra`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Section 10(13A) rule: Minimum of (1) Actual HRA received, (2) Rent paid - 10% of Basic+DA, (3) 50% of Basic+DA for Metro or 40% for Non-Metro.

19. **Capital Gains Tax Calculator — Budget 2024 (`CalculatorType.CAPITAL_GAINS`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateCapitalGains`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Transfers post 23 July 2024: Equity STCG 20% (Section 111A); Equity LTCG 12.5% (Section 112A) with ₹1,25,000 annual exemption; Real estate LTCG 12.5% without indexation (>= 24 months); 4% Health & Education cess.

20. **Crypto & Virtual Digital Assets Tax (`CalculatorType.CRYPTO_TAX`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateCryptoTax`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Section 115BBH: Flat 30% tax on gains + 4% cess (effective 31.2%) + 1% TDS u/s 194S on transfer value; zero loss set-off across assets.

21. **GST Calculation Engine (Status in Codebase)**
    - *Models Present:* `GstModels.kt` (`GstCalculationMode`, `GstSupplyType`, `GstRateOption`, `GstHsnDirectory`, `GstCalculationResult`).
    - *Calculator Screen Status:* Currently defined as data models and HSN directory; standalone GST interactive UI sheet is NOT yet registered in `CalculatorType` enum. (Documented as an uncompleted Phase from prior session; see Defect Log).

---

### Category C: Career, Life Goals & Diagnostics
22. **Savings Goal Tracker (`CalculatorType.SAVINGS_GOAL_TRACKER`)**
    - *Source File:* `SavingsGoal.kt`, `SavingsGoalManager.kt`, `SavingsGoalTrackerView.kt`
    - *Features:* Target creation (Home, Travel, Emergency, Vehicle, Custom), progress bars, timeline projections based on monthly savings velocity, "Boost Savings" sensitivity calculator, SharedPreferences persistence.

23. **Rent vs Buy Decision Engine (`CalculatorType.RENT_VS_BUY`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateRentVsBuy`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* 20-year net worth comparison: Buying (down payment, EMI, property appreciation, maintenance) vs Renting (rent expense, rental inflation, investing down payment & EMI surplus in index funds).

24. **Retirement Planning Corpus (`CalculatorType.RETIREMENT`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateRetirement`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Inflation-adjusted monthly expense projections at retirement, life expectancy modeling, required retirement corpus, monthly SIP needed to bridge the gap.

25. **₹1 Crore Milestone Goal Planner (`CalculatorType.ONE_CRORE_GOAL`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateOneCroreGoal`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Reverse compounding SIP formula to reach exactly ₹1,00,00,000 across customized time horizons.

26. **Salary Hike & Appraisal In-Hand Impact (`CalculatorType.SALARY_HIKE`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateSalaryHike`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Percentage hike on CTC, breakdown of revised basic/allowances, tax leakage, and realistic monthly in-hand net bump.

27. **Job Offer Comparison (`CalculatorType.JOB_OFFER_COMPARE`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateJobOfferComparison`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Compares Offer A vs Offer B across fixed pay, variable performance bonuses, PF deductions, taxes, and monthly liquid take-home.

28. **Financial Health Score & Audit (`CalculatorType.HEALTH_SCORE`)**
    - *Source File:* `FinancialCalculators.kt` (`calculateFinancialHealthScore`), `CalculatorDetailSheet.kt`
    - *Formula Convention:* Transparent 0-100 diagnostic score assessing Savings Rate (30 pts), Debt-to-Income / EMI ratio (30 pts), Emergency Buffer (20 pts), and Insurance Protection (20 pts).

29. **Side-by-Side Product Comparison Sheet**
    - *Source File:* `SideBySideComparisonSheet.kt`
    - *Features:* Dual-input comparative model for comparing 2 Loan EMIs (interest difference, monthly savings) or 2 SIPs (corpus difference).

---

## 4. UI Components, Dashboards & Interactive Features

| Component | Source File | Key Features |
| :--- | :--- | :--- |
| **Hero Section** | `HeroSection.kt` | Brand tagline, CTA to explore calculators, quick financial health diagnostic launch |
| **Dashboard Preview Section** | `DashboardPreviewSection.kt` | 8 interactive preview cards: (1) Crorepati SIP/SWP spotlight, (2) Emergency Fund buffer, (3) Loan EMI quick estimator, (4) Tax Regime compare, (5) Financial Health Score, (6) Savings Goal tracker preview, (7) Global Currency preview, (8) EMI Reminder & Calendar preview card |
| **Favorite Calculators Section** | `FavoriteCalculatorsSection.kt` | Horizontal scroll of bookmarked tools with persistent star toggles |
| **Quick Access Calculators** | `QuickAccessCalculatorsSection.kt` | Grid of top financial tools with category filters |
| **Affiliate Partner Showcase** | `AffiliateComponents.kt`, `AffiliateModels.kt` | Transparent partner cards (Zerodha Coin, Stable Money, BankBazaar, PolicyBazaar, Niyo Global) with clear regulatory disclosures ("SEBI/RBI Regulated Partner • Zero fee charged by NexzyMoney") |
| **Interactive Charts** | `RechartsStyleCharts.kt`, `CustomCharts.kt` | Pure Jetpack Compose canvas charts: Area growth charts, Bar comparison charts, Donut breakdown charts, Amortization curves with drag-scrubbing tooltips |
| **Global Search & Filter** | `CalculatorsScreen.kt` | Real-time query search filtering names, categories, descriptions; category chips (All, Favorites, Investing, Loans & Taxes, Career & Goals) |
| **Financial Guides Screen** | `FinancialGuidesScreen.kt` | 6 educational guides: (1) 50:30:20 Budgeting Rule, (2) Budget 2024 Tax Guide, (3) Home Loan Prepayment Strategies, (4) Power of Compounding & SIPs, (5) Building an Emergency Fund, (6) Retirement Planning |
| **Gemini AI Chat Advisor** | `GeminiChatScreen.kt`, `GeminiChatService.kt` | Multi-turn conversational financial advice with quick suggestion prompts, markdown rendering, and local financial rulebook fallback when API key is unconfigured |

---

## 5. Persistence, Security, Privacy & Compliance Architecture

- **Local Storage:** Client-side only. All user preferences, goals, and loan schedules remain in sandboxed private `SharedPreferences`.
- **Zero Account Wall:** No bank credentials, PAN cards, Aadhaar, or passwords required or stored.
- **PDF Report Generation:** Reports are created entirely on-device using Android `PdfDocument`. Files are saved exclusively to `context.cacheDir/reports` and exposed via Android `FileProvider` with temporary read permission flags (`FLAG_GRANT_READ_URI_PERMISSION`).
- **Contact Details Handling:** Email and phone inputs in `DownloadReportDialog.kt` are used solely for embedding into the generated PDF metadata. No network transmission or third-party exfiltration occurs.
- **Affiliate Disclosures:** All partner cards display prominent disclosures stating partner regulatory status and confirming that no commission alterations affect user calculation outputs.
