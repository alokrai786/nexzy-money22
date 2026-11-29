# NexzyMoney — Prompt 8O: Final External QA & Remediation Verification Report

**Report Date:** 2026-11-29  
**Reference Remediation Report:** `docs/PROMPT_8N_RELEASE_BLOCKER_REMEDIATION_REPORT.md`  
**Reference Readiness Audit:** `docs/PROMPT_8M_FINAL_RELEASE_READINESS_AUDIT.md`  
**Application Identity:** `NexzyMoney` (`applicationId = "com.aistudio.nexzymoney.vpxqra"`, `namespace = "com.example"`, `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`)  
**External GitHub Actions Run URL:** **NOT EXECUTED YET** *(Workspace has no `.git/` repository or remote configured; zero unauthorized Git initialization or push performed)*  
**Commit SHA:** **NONE (Local Uncommitted Workspace)**  
**Release Verdict:** **NO-GO FOR PRODUCTION RELEASE (CONDITIONAL HOLD)** — All local Prompt 8N/8N-R remediations compiled cleanly and passed `258/258` tests across 31 pure-JVM and cached SDK-34 suites, and `.github/workflows/android-external-qa.yml` is now updated to execute the Prompt 8N remediation suites alongside the 8 SDK-36 suites, 2 Prompt 8D suites, and 4 regression suites. Production readiness **cannot** be declared until the owner pushes to GitHub, completes the external CI run cleanly, and signs off on the physical-device verification checklist.

---

## 1. Phase 1 — Reconciled Source, Test & Configuration Change Inventory

Verified by direct inspection of workspace files on disk against `docs/PROMPT_8N_RELEASE_BLOCKER_REMEDIATION_REPORT.md`:

### A. Production Source & String Resources Modified in Prompt 8N / 8N-R (22 Files)

| Category | File Path | Verified Change Reconciled on Disk |
|---|---|---|
| **FAQ Scroll Testability** | `app/src/main/java/com/example/ui/screens/CalculatorsScreen.kt` | Added `.testTag("calculators_lazy_column")` at line `146` for deterministic `LazyColumn` FAQ scroll verification. |
| **Affiliate CTA Gate (P0-2)** | `app/src/main/java/com/example/model/AffiliateModels.kt` | Cleared placeholder `"NEXZYFREE"` promo code; added `partnerUrl`, `isIntegrationActive`, `hasVerifiedDestination`, `AffiliateRepository.isAffiliateEnabled = false`, `activeOffers`, and `getActiveOfferForCalculator(...)`. |
| **Affiliate CTA UI (P0-2)** | `app/src/main/java/com/example/ui/components/AffiliateComponents.kt` | Gated `AffiliateContextualCard` & `AffiliatePartnerShowcaseSection`; removed fake `"Redirecting..."` Toast; restricted promo code & `Intent.ACTION_VIEW` in `AffiliateOfferDetailSheet` to verified `https://` destinations (otherwise disabled `"Partner Link Unavailable"`). |
| **Affiliate Banner Gating** | `app/src/main/java/com/example/ui/components/DashboardPreviewSection.kt` | Gated SIP/SWP inline banners and detail sheet (`lines 798, 963, 997`) behind `AffiliateRepository.getActiveOfferForCalculator(...)` and `hasVerifiedDestination`. |
| **Affiliate Forex Gating** | `app/src/main/java/com/example/ui/screens/CurrencyConverterView.kt` | Switched `affiliateOffer` (`line 98`) to `AffiliateRepository.getActiveOfferForCalculator(CalculatorType.CURRENCY_CONVERTER)` and gated card/sheet rendering. |
| **Gemini Error Mapping (P1-2)** | `app/src/main/java/com/example/service/GeminiChatService.kt` | Preserved `gemini-3.8-flash` / `gemini-3.5-flash-lite`; classified `429`/`RESOURCE_EXHAUSTED`/quota and `404`/`NOT_FOUND`/unsupported-model errors in `formatUserFacingError`. |
| **Loan Explainer Error Mapping** | `app/src/main/java/com/example/service/LoanCardTermsAnalyzerService.kt` | Preserved `gemini-3.8-flash`; mapped `429`/`RESOURCE_EXHAUSTED`/quota and `404`/`NOT_FOUND`/unsupported-model failures to `TermsAnalysisOutcome.Error`. |
| **Async PDF Core (P1-3)** | `app/src/main/java/com/example/utils/PdfGenerator.kt` | Added `generatePdfAsync` and `generateAndShareAsync` (`ioDispatcher` for rendering/disk I/O; `Dispatchers.Main.immediate` for chooser `Intent`). |
| **Async PDF Wrapper** | `app/src/main/java/com/example/utils/PdfReportGenerator.kt` | Added `generatePdfOnlyAsync` and `generateAndShareReportAsync`. |
| **Async Share Card & PDF** | `app/src/main/java/com/example/utils/HistoryShareHelper.kt` | Split `generateImageCardFile` (`ioDispatcher`) and `shareImageCardFile` (`Dispatchers.Main.immediate`) in `generateAndShareImageCardAsync`; added `generateAndSharePdfOnDemandAsync`. |
| **Async PDF Dialogs & History** | `app/src/main/java/com/example/ui/components/DownloadReportDialog.kt` | Moved `PdfReportGenerator.generateAndShareReportAsync` into `coroutineScope.launch`, guarded repeat clicks with `isGenerating`, preserved `CancellationException`, and cleared flag in `finally`. |
| **Async Gemini PDF Export** | `app/src/main/java/com/example/ui/components/AskGeminiAnalysisDialog.kt` | Added `isGeneratingPdf` spinner/disable state (`lines 79, 534-579`) and async `generateAndShareReportAsync` launch. |
| **Async History Share Sheet** | `app/src/main/java/com/example/ui/screens/HistoryScreen.kt` | Switched `ShareMode.IMAGE_CARD` and `ShareMode.PDF` (`lines 460, 466`) to suspend helpers inside `coroutineScope.launch`. |
| **Tax Year & Count Copy (P1-4)** | `app/src/main/java/com/example/ui/screens/AboutScreen.kt` | Updated line `167` to `"FY 2026-27 (AY 2027-28) New Regime slabs (₹75k standard deduction, ₹12L 87A rebate)"`. |
| **AI Screen Copy & Count** | `app/src/main/java/com/example/ui/screens/GeminiChatScreen.kt` | Updated `"All 44 financial calculators"` -> `${CalculatorType.enabledCalculators.size}` (`45`) and `"Budget 2024"` -> `"FY 2026-27 Tax Slabs"` (`lines 101, 256`). |
| **Hero Banner Tax Year Copy** | `app/src/main/java/com/example/ui/components/HeroSection.kt` | Updated line `222` to `"FY 2026-27 Tax Slabs"` and preserved `${CalculatorType.enabledCalculators.size} Calculators`. |
| **Insights Section Copy** | `app/src/main/java/com/example/ui/components/FinancialInsightsSection.kt` | Updated insight card copy (`line 88`) to `FY 2026-27` / `₹12.75L`. |
| **Lumpsum Disclaimer Copy** | `app/src/main/java/com/example/ui/screens/LumpsumCalculatorView.kt` | Updated `"Budget 2024:"` -> `"Current Rules:"` (`line 354`). |
| **Capital Gains Desc Copy** | `app/src/main/java/com/example/model/CalculatorModels.kt` | Updated `CAPITAL_GAINS` `shortDesc`/`badge` to `FY 2026-27` / `LTCG / STCG` without modifying any IDs, categories, or release flags. |
| **Campaign Headline Copy** | `app/src/main/java/com/example/model/ThematicCampaign.kt` | Updated `CampaignPack.TAX_AND_WEALTH.headline` (`line 116`) to `"FY 2026-27 Regimes, Capital Gains & High Alpha"`. |
| **English Strings** | `app/src/main/res/values/strings.xml` | Updated `label_regime_new` (`"New Regime (FY 2026-27)"`) and `sub_cap_gains` (`"LTCG 12.5% & STCG 20% Rules"`). |
| **Hindi Strings** | `app/src/main/res/values-hi/strings.xml` | Updated `label_regime_new` and `sub_cap_gains` to matching FY 2026-27 Hindi labels. |

### B. Test, CI Workflow & Documentation Files Modified / Created

| Scope | File Path | Status | Verified Purpose |
|---|---|---|---|
| **Prompt 8N Tests** | `app/src/test/java/com/example/CalculatorsFaqUiTest.kt` | Modified | Added `performScrollToKey("calculators_faq_section")`, `performScrollToNode(...)`, and `performScrollTo()` after FAQ expansion without weakening assertions. |
| **Prompt 8N Tests** | `app/src/test/java/com/example/GeminiServiceSecurityAndModelTest.kt` | Modified | Added 429 quota and 404 unsupported-model error tests for `GeminiChatService` and `LoanCardTermsAnalyzerService` (`9/9` tests). |
| **Prompt 8N Tests** | `app/src/test/java/com/example/AffiliateCtaRemediationTest.kt` | Created | Verified `AffiliateRepository` release gate, suppressed cards/showcases, hidden `NEXZYFREE`, and disabled CTA (`4/4` tests). |
| **Prompt 8N-R Tests** | `app/src/test/java/com/example/PdfAsyncAndCopyRemediationTest.kt` | Created | Verified off-caller-thread `PdfGenerator.generatePdfAsync`, worker-thread PNG card creation, and FY 2026-27 / `45` calculator copy (`3/3` tests). |
| **Prompt 8O CI Workflow** | `.github/workflows/android-external-qa.yml` | Updated in 8O | Added `Run Prompt 8N Remediation Verification Suites` (`remediation_8n`) and standardized `REGRESSION_STATUS` / `REMEDIATION_STATUS` (`PASS`/`BLOCKED`/`FAIL`) logging without duplicating earlier suites. |
| **Documentation** | `docs/PROMPT_8N_RELEASE_BLOCKER_REMEDIATION_REPORT.md` | Created in 8N-R | 12-section remediation report. |
| **Documentation** | `docs/PROMPT_8O_FINAL_EXTERNAL_QA_REPORT.md` | Created in 8O | Final external QA & verification report. |

### C. Build & SDK Configuration Reconciliation (Unaltered)
Confirmed via `app/build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, and `.gitignore`:
- `applicationId = "com.aistudio.nexzymoney.vpxqra"`, `namespace = "com.example"`, `compileSdk = 36.1`, `targetSdk = 36`, `minSdk = 24`.
- Gradle wrapper remains `9.3.1`; Kotlin `2.2.10`, Coroutines `1.10.2`, Robolectric `4.16.1`, and `com.google.firebase:firebase-ai` are completely untouched.
- `.gitignore` preserves `qa-logs/`, `.env`, keystores, and secrets exclusions.

---

## 2. Phase 2 — GitHub Actions External QA Workflow Verification & Owner Push Checklist

### A. `.github/workflows/android-external-qa.yml` Audit Results

| Requirement | Workflow Verification Result | Evidence in `.github/workflows/android-external-qa.yml` |
|---|---|---|
| Uses project Gradle wrapper (`./gradlew` `9.3.1`) | **VERIFIED** | `gradle/wrapper/gradle-wrapper.properties` (`9.3.1`), `compile` (`line 50-51`), `setup-gradle@v4` |
| Installs Android SDK `36.1` & build tools `36.0.0` | **VERIFIED** | `sdkmanager "platforms;android-36.1" "build-tools;36.0.0" "platform-tools"` (`line 33`) |
| Compiles app & unit-test Kotlin before QA | **VERIFIED** | `./gradlew :app:compileDebugKotlin :app:compileDebugUnitTestKotlin --console=plain` (`line 51`) |
| Runs all 8 mandatory SDK-36 Robolectric suites | **VERIFIED** | Step `robolectric_8` (`lines 53-60`) invokes `bash ./run_qa_tests.sh` |
| Runs `HomeRedesignNavigationUiTest` & `HomeSixCategoryMappingTest` | **VERIFIED** | Step `home_redesign_qa` (`lines 62-85`) |
| Runs the 4 mandatory regression suites | **VERIFIED** | Step `regression_4` (`lines 87-113`): `IncomeTaxEngineTest`, `FinalRegressionTest`, `WhatsAppShareHelperTest`, `FinancialCalculatorsTest` |
| Runs all relevant Prompt 8N remediation tests | **VERIFIED (Added in 8O)** | Step `remediation_8n` (`lines 115-142`): `CalculatorsFaqUiTest`, `CalculatorsFaqCatalogTest`, `AffiliateCtaRemediationTest`, `GeminiServiceSecurityAndModelTest`, `PdfAsyncAndCopyRemediationTest` |
| Zero duplicate suite execution | **VERIFIED** | `8 + 2 + 4 + 5 = 19` disjoint test classes across the 4 QA steps |
| Fails workflow on `FAIL` **or** `BLOCKED` | **VERIFIED** | `run_qa_tests.sh` exits `1` on any `FAILED` or `BLOCKED_ENV`; `home_redesign_qa`, `regression_4`, and `remediation_8n` explicitly log `PASS`/`BLOCKED`/`FAIL` and `exit "${*_EXIT}"` non-zero |
| Archives per-suite logs, exit codes & JUnit XML | **VERIFIED** | Archives `qa-logs/` (`robolectric-8/`, `home-redesign/`, `regression-4/`, `remediation-8n/`), `app/build/test-results/testDebugUnitTest/`, and `app/build/reports/tests/testDebugUnitTest/` |
| Artifact upload runs even after test failure | **VERIFIED** | `if: always()` on `Publish QA Summary to Job Summary` (`line 145`) and `Upload QA Logs, Exit Codes, and JUnit XML Artifacts` (`line 188`, artifact `nexzymoney-external-qa-evidence-${{ github.run_number }}`, `retention-days: 30`) |

### B. Owner Push Checklist (Required — Workspace Has No `.git/` Directory)

Because this container has no `.git/` repository or remote (and automated Git initialization/push is strictly prohibited without owner authorization), execute these exact steps from your local workstation after exporting the workspace ZIP:

1. **Confirm Hygiene Exclusions:** Verify `.gitignore` is intact so `qa-logs/`, `local.properties`, `.env`, and `*.jks`/`*.keystore` are excluded from version control (`git status` must **not** stage `qa-logs/20261126_161857/` or `app/build/`).
2. **Initialize / Stage / Commit on `main`:**
   ```bash
   git init
   git branch -M main
   git add .
   git status   # Verify .github/workflows/android-external-qa.yml, gradlew, run_qa_tests.sh, and all 8N/8O edits are staged
   git commit -m "NexzyMoney: Prompt 8D-8O release remediation and external QA pipeline"
   ```
3. **Push to GitHub & Trigger Workflow:**
   ```bash
   git remote add origin <YOUR_GITHUB_REPO_URL>
   git push -u origin main
   ```
   GitHub Actions triggers **`Android External Robolectric QA`** automatically on `push` to `main` (or trigger manually via **Actions -> Android External Robolectric QA -> Run workflow**).
4. **Collect & Inspect CI Evidence:**
   - Record the **GitHub Actions Run URL** and **Commit SHA**.
   - Download **`nexzymoney-external-qa-evidence-<run_number>`** and verify:
     - `qa-logs/robolectric-8/summary.txt` (`Passed : 8`, `Failed : 0 (Env/Dependency Blocked: 0)` — or triage legacy pre-8D UI failures in `ProductRestructuringTest`, `PostRestructuringQaVerificationTest`, `NexzyDesignSystemAndRedesignTest` if still un-migrated).
     - `qa-logs/home-redesign/exit_code.txt` (`HOME_REDESIGN_STATUS=PASS`, `HOME_REDESIGN_EXIT_CODE=0`).
     - `qa-logs/regression-4/exit_code.txt` (`REGRESSION_STATUS=PASS`, `REGRESSION_EXIT_CODE=0`).
     - `qa-logs/remediation-8n/exit_code.txt` (`REMEDIATION_STATUS=PASS`, `REMEDIATION_EXIT_CODE=0`).
5. **Recommended Full-Suite Verification Command on Clean CI / Workstation:** Also run `./gradlew :app:testDebugUnitTest --tests "com.example.CardMatchUiTest" --tests "com.example.LoanCardTermsExplainerTest" --tests "com.example.PlayStoreReadinessTest" --tests "com.example.BackupSecurityRulesTest" --console=plain` to verify the remaining SDK-36 feature/security suites outside the 19-suite workflow set.

---

## 3. Suite-by-Suite Verification Status Matrix (`PASS` / `FAIL` / `BLOCKED`)

> Strict classification rule applied: zero unexecuted or container-blocked suites are marked `PASS`.

### A. Eight Mandatory SDK-36 Robolectric Suites (`run_qa_tests.sh`)

| # | Suite Name | Local Container Status | External GitHub CI Status | Evidence / Blocker |
|---:|---|---|---|---|
| 1 | `IncomeTaxContainmentTest` | **BLOCKED** | **BLOCKED (Pending Push)** | Maven Central HTTP 429 on `16-robolectric-13921718-i7.jar` (`qa-logs/20261126_161857/summary.txt`) |
| 2 | `IncomeTaxUiAndPdfTest` | **BLOCKED** | **BLOCKED (Pending Push)** | Re-confirmed `MavenArtifactFetcher.java:129` HTTP 429 on `2026-11-29T15:46Z` (`task-507`) |
| 3 | `ProductRestructuringTest` | **BLOCKED** | **BLOCKED (Pending Push)** | Same SDK-36 Maven 429 *(also carries known pre-8D UI tag divergence)* |
| 4 | `PostRestructuringQaVerificationTest` | **BLOCKED** | **BLOCKED (Pending Push)** | Same SDK-36 Maven 429 *(also carries known pre-8D UI tag divergence)* |
| 5 | `NexzyDesignSystemAndRedesignTest` | **BLOCKED** | **BLOCKED (Pending Push)** | Same SDK-36 Maven 429 *(also carries known pre-8D UI tag divergence)* |
| 6 | `PdfGeneratorTest` | **BLOCKED** | **BLOCKED (Pending Push)** | Re-confirmed `MavenArtifactFetcher.java:129` HTTP 429 on `2026-11-29T15:46Z` (`task-507`) |
| 7 | `BiometricSecurityTest` | **BLOCKED** | **BLOCKED (Pending Push)** | Same SDK-36 Maven 429 (`docs/PROMPT_8M_FINAL_RELEASE_READINESS_AUDIT.md`) |
| 8 | `FirebaseAppCheckSecurityTest` | **BLOCKED** | **BLOCKED (Pending Push)** | Same SDK-36 Maven 429 (`docs/PROMPT_8M_FINAL_RELEASE_READINESS_AUDIT.md`) |

### B. Prompt 8D Home Redesign Suites (`home_redesign_qa`)

| Suite Name | Local Container Status | External GitHub CI Status | Evidence / Result |
|---|---|---|---|
| `HomeRedesignNavigationUiTest` | **BLOCKED** (`0 executed`) | **BLOCKED (Pending Push)** | Re-confirmed `MavenArtifactFetcher.java:129` HTTP 429 on `2026-11-29T15:46Z` (`task-507`) |
| `HomeSixCategoryMappingTest` | **PASS (`3/3`)** | **PENDING CI RUN** | `app/build/test-results/testDebugUnitTest/TEST-com.example.HomeSixCategoryMappingTest.xml` (`2026-11-29T15:37:37Z`) |

### C. Four Mandatory Regression Suites (`regression_4`)

| Suite Name | Local Container Status | External GitHub CI Status | XML Evidence (`2026-11-29T15:37Z`) |
|---|---|---|---|
| `IncomeTaxEngineTest` | **PASS (`11/11`)** | **PENDING CI RUN** | `TEST-com.example.IncomeTaxEngineTest.xml` (`0` failures) |
| `FinalRegressionTest` | **PASS (`7/7`)** | **PENDING CI RUN** | `TEST-com.example.FinalRegressionTest.xml` (`0` failures) |
| `WhatsAppShareHelperTest` | **PASS (`3/3`)** | **PENDING CI RUN** | `TEST-com.example.WhatsAppShareHelperTest.xml` (`0` failures, SDK 34) |
| `FinancialCalculatorsTest` | **PASS (`11/11`)** | **PENDING CI RUN** | `TEST-com.example.FinancialCalculatorsTest.xml` (`0` failures) |

### D. Five Prompt 8N Remediation Verification Suites (`remediation_8n`)

| Suite Name | Local Container Status | External GitHub CI Status | XML Evidence (`2026-11-29T15:37Z`) |
|---|---|---|---|
| `CalculatorsFaqUiTest` | **PASS (`3/3`)** | **PENDING CI RUN** | `TEST-com.example.CalculatorsFaqUiTest.xml` (SDK 34, `0` failures) |
| `CalculatorsFaqCatalogTest` | **PASS (`3/3`)** | **PENDING CI RUN** | `TEST-com.example.CalculatorsFaqCatalogTest.xml` (`0` failures) |
| `AffiliateCtaRemediationTest` | **PASS (`4/4`)** | **PENDING CI RUN** | `TEST-com.example.AffiliateCtaRemediationTest.xml` (SDK 34, `0` failures) |
| `GeminiServiceSecurityAndModelTest` | **PASS (`9/9`)** | **PENDING CI RUN** | `TEST-com.example.GeminiServiceSecurityAndModelTest.xml` (`0` failures) |
| `PdfAsyncAndCopyRemediationTest` | **PASS (`3/3`)** | **PENDING CI RUN** | `TEST-com.example.PdfAsyncAndCopyRemediationTest.xml` (SDK 34, `0` failures) |

### E. Remaining Local Verified Pure-JVM & SDK-34 Suites (`21 Additional Suites — 201/201 PASS`)
All 21 additional verified suites (`AccountDeletionManagerTest` `5`, `BonusCalculatorTest` `21`, `CardMatchEngineTest` `7`, `DebtPayoffEngineTest` `6`, `ExampleUnitTest` `6`, `FinanceCalculatorsTest` `11`, `FinancialGuidesContentTest` `4`, `FinancialInsightsTest` `1`, `FinancialValidationAndEdgeCasesTest` `14`, `GstAndCapitalGainsTest` `24`, `HistoryDaoAndRepositoryTest` `6`, `MergedCalculatorsRegressionTest` `21`, `NewCalculatorsDomainTest` `10`, `NpsVatsalyaCalculatorTest` `19`, `PortfolioSnapshotTest` `5`, `RoomHistoryMigrationTest` `2`, `RoomLegacyPlansMigrationTest` `7`, `SecurityHardeningAuditTest` `4`, `StockAverageChargesGoldenTest` `5`, `StockTradingCalculatorsTest` `15`, `UnifiedReminderLogicTest` `8`) passed (`0` failures) in `app/build/test-results/testDebugUnitTest/` (`2026-11-29T15:37:19Z`–`15:37:40Z`), bringing total locally verified execution to **`31/31` suites (`258/258` tests PASS)**.

---

## 4. Phase 4 — Calculator Integrity Verification Results

Inspected directly in `app/src/main/java/com/example/model/CalculatorModels.kt` and `app/src/main/java/com/example/MainActivity.kt`:

- **45 Registered Calculator IDs:** `CalculatorType.enabledCalculators.size == 45` (`32` grid calculators, `13` non-grid calculators), verified by `HomeSixCategoryMappingTest` (`3/3 PASS`) and `PdfAsyncAndCopyRemediationTest` (`3/3 PASS`).
- **Zero Duplicates / Zero Missing Entries:** All 45 `CalculatorType` enum entries are `isReleaseEnabled = true` and mapped 1:1 in `sixCategoryOrderedCalculators` (`CalculatorModels.kt:809-867`).
- **Six Approved Categories Preserved:** `GenZ Finance` (`8`), `Loans & EMI` (`8`), `SIP & Mutual Funds` (`10`), `Tax & Salary` (`9`), `Retirement & Insurance` (`7`), `Business & GST` (`3`) — total `45`.
- **Four Approved Bottom Navigation Tabs Preserved:** `MainActivity.kt:523-611` renders `Home` (`nav_item_home`), `Calculators` (`nav_item_calculators` with `45` badge), `Card Compare` (`nav_item_card_compare`), and `Loan Explainer` (`nav_item_loan_explainer`) across `NavigationBar` and `NavigationRail`.
- **Financial Formulas Preserved:** Zero edits to math engines, tax slabs, or `TaxSlabConfig.kt`; all `14` pure-JVM calculation suites passed without modification.

---

## 5. Phase 3 — Physical-Device Verification Status & Checklist

**Physical-Device Execution Status:** **NOT EXECUTED / PENDING** *(No Android Emulator, ADB, or physical device is connected in this container; zero device checks are claimed as passed).*

Execute this exact 10-area QA checklist on an Android device (or Internal Testing track release build) and record Pass/Fail evidence before release sign-off:

| # | Area | Physical-Device Test Steps & Pass Criteria | Status |
|---:|---|---|---|
| **1** | **Home Six-Category Navigation** | Launch app -> verify Daily Financial Insight banner sits directly above the 6 category cards (`GenZ Finance`, `Loans & EMI`, `SIP & Mutual Funds`, `Tax & Salary`, `Retirement & Insurance`, `Business & GST`) in 2x3 layout, directly above Saved Goals & Plans. Tap each category card and verify Calculators opens filtered to that category. Confirm 4 bottom tabs (`Home`, `Calculators`, `Card Compare`, `Loan Explainer`) switch cleanly and system Back returns cleanly. | **PENDING** |
| **2** | **Calculators FAQ** | Open `Calculators` tab -> scroll to `Frequently Asked Questions` -> verify default item (`faq_sip_one_crore`) is expanded, tap other FAQ items to expand/collapse, tap `Expand All` / `Collapse All`, toggle category vs `All` filter, and tap `Open Calculator` button to verify launch of target calculator (e.g., `INCOME_TAX`, `GST`). | **PENDING** |
| **3** | **All 45 Calculator Registrations** | In `Calculators`, verify badge/header shows `45`, search bar locates both grid (`32`) and non-grid (`13`, e.g., `One Crore`, `Crorepati SIP`, `Crypto Tax`, `Personal Loan`, `EMI Reminder`, `Saved Plans`) entries, and every tile opens its working calculator view. | **PENDING** |
| **4** | **Income Tax Calculations** | Open `Income Tax` calculator -> confirm `FY 2026-27 (AY 2027-28)` authority banner -> test ₹12,75,000 salaried New Regime (verify ₹75k std deduction + ₹12L Section 87A rebate = ₹0 tax), ₹13,00,000 marginal relief, Old Regime (`80C`/`80D`/age slabs), and NRI/HUF exclusions. Verify `AboutScreen` and `strings` reflect `FY 2026-27`. | **PENDING** |
| **5** | **PDF Generation & Sharing** | On a calculator result (and inside `Ask Gemini Analysis` & `History`), open `Download PDF Report`, enter valid email/mobile, tap `Download PDF` -> verify spinner shows, button disables against double-tap, UI remains smooth (no frame freeze/StrictMode drop), and Android Share Sheet opens a readable multi-page watermarked PDF (plus Hindi/Devanagari glyph check and History PNG image card share). | **PENDING** |
| **6** | **Affiliate CTA Behavior** | Open `Home`, `SIP`, `FIRE`, `Currency Converter`, and `CalculatorDetailSheet` -> confirm **zero** placeholder partner cards (`AffiliatePartnerShowcaseSection` / `AffiliateContextualCard` / Forex card hook) and **zero** `"NEXZYFREE"` promo codes or fake `"Redirecting..."` Toasts appear while `AffiliateRepository.isAffiliateEnabled == false`. | **PENDING** |
| **7** | **Gemini AI Request & Error Handling** | Open `Ask Gemini` / `GeminiChatScreen` (`gemini-3.8-flash` & `gemini-3.5-flash-lite` switcher) and `Loan Explainer` (PDF/photo upload via Photo Picker) -> test (a) live online response with valid App Check, (b) Airplane Mode network error message, (c) quota/rate-limit handling, and confirm zero `"404 NOT_FOUND"` or raw exception leaks and zero fake finance fallback answers. | **PENDING** |
| **8** | **Auth & Firebase App Check** | Trigger Google Sign-In via `CredentialManager` -> verify sign-in completes cleanly, Firestore sync saves/reads under `users/{uid}`, `Biometric Lock` / PIN settings lock on background (`FLAG_SECURE` blocks screenshots/Recents preview), and `Delete My Data` clears account & local records. | **PENDING** |
| **9** | **Saved Goals, Favorites & History** | Toggle Favorites stars across calculators, create/edit a Savings Goal, run a calculation and verify it appears in History, reload after cold app kill (Room v7 persistence), and schedule/cancel an EMI Reminder notification. | **PENDING** |
| **10** | **Dark/Light Theme & Responsive Layouts** | Toggle Light / Dark / System themes across all 4 tabs, FAQ, PDF dialog, and calculators; test portrait phone (`Compact`) and tablet/foldable (`Medium`/`Expanded` showing `NavigationRail` and centered `widthIn` panes) for zero clipping or illegible contrast. | **PENDING** |

---

## 6. Remaining P0 / P1 / P2 Blockers & Final Release Recommendation

### Remaining Blockers
- **`P0-1` (BLOCKED — EXTERNAL):** GitHub push and external execution of `.github/workflows/android-external-qa.yml` to resolve all 8 `run_qa_tests.sh` suites (`PdfGeneratorTest`, `IncomeTaxUiAndPdfTest`, `BiometricSecurityTest`, `FirebaseAppCheckSecurityTest`, `IncomeTaxContainmentTest`, etc.), `HomeRedesignNavigationUiTest`, plus `CardMatchUiTest`, `LoanCardTermsExplainerTest`, `PlayStoreReadinessTest`, and `BackupSecurityRulesTest`.
- **`P1-2` (PENDING DEVICE):** Live end-to-end physical-device smoke test of `Firebase.ai` (`gemini-3.8-flash`, `gemini-3.5-flash-lite`), Play Integrity App Check, Credential Manager Google Auth, and Remote Config against Firebase project `gen-lang-client-0264727022`.
- **`P1-5` (EXTERNAL OPS):** Verify HTTPS `200 OK` hosting of `https://nexzy.online/terms` and `https://nexzy.online/privacy-policy` and complete Play Console Data Safety & Financial Features declarations.
- **`P1-6` (OPEN CI TEST ALIGNMENT):** Reconcile or retire the 6 legacy pre-8D UI test files (`ProductRestructuringTest`, `PostRestructuringQaVerificationTest`, `NexzyDesignSystemAndRedesignTest`, `HomeGroupCardsTest`, `HomeScreenRedesignUiTest`, `HeroCardUiTest`) that assert removed pre-8D test tags (`nav_item_tools`, `home_featured_tile_*`), which will fail in CI until migrated to the Prompt 8D spec.
- **`P1-7` (OPEN PRODUCT DECISION):** Confirm v1.0 ships with free client-throttled AI (`AITokenManager`) and matching Play Store/About disclosures, or implement Play Billing + server credit ledger (`docs/NEXZYMONEY_MONETIZATION_SPEC.md`).
- **`P2` (POLISH):** Clear `financial_sync_meta` inside `AccountDeletionManager`, enforce user-chosen fallback PIN instead of `"1234"` default in `BiometricAuthManager`, decompose `CalculatorDetailSheet.kt`, and align offline rules sync toast wording.

### Final Release Recommendation
**STATUS: DO NOT DECLARE PRODUCTION-READY (CONDITIONAL HOLD).**  
Local remediation and regression testing are verified (`compile_applet` PASS; `258/258` pure-JVM & SDK-34 tests PASS), and the GitHub Actions QA workflow is fully wired including Prompt 8N verification. Final release approval requires: (1) executing the Owner Push Checklist and obtaining clean external CI artifacts, (2) resolving or scoping the 6 pre-8D legacy UI test suites, (3) completing the 10-point Physical-Device Verification Checklist (including live Firebase AI & App Check), and (4) verifying live `nexzy.online` privacy/terms URLs and Play Console disclosures.
