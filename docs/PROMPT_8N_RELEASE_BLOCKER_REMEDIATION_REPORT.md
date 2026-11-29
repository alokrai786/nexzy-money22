# NexzyMoney — Prompt 8N / 8N-R: Release Blocker Remediation Report

**Report Date:** 2026-11-29  
**Reference Audit:** `docs/PROMPT_8M_FINAL_RELEASE_READINESS_AUDIT.md`  
**Application Identity:** `NexzyMoney` (`applicationId = "com.aistudio.nexzymoney.vpxqra"`, `namespace = "com.example"`, `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`)  
**Release Verdict:** **HOLD — NOT PRODUCTION-READY YET** *(All feasible code/copy/async-PDF/FAQ/affiliate/AI-error blockers are resolved and verified across 31 cached/JVM test suites totaling `258/258 PASS`, while external SDK-36 GitHub Actions CI, live device Firebase AI inference, Play Console legal URLs/disclosures, and legacy pre-8D test updates remain pending external verification).*

---

## 1. Previous Execution Recovery Status

Resumption began after the previous Prompt 8N run was interrupted by execution quota while completing Phase 6 verification. Initial workspace recovery inspected root files, `docs/`, existing production/test diffs on disk, and fresh Gradle execution:

| Prompt 8N Phase / Scope | Recovery Status at Start of 8N-R | Final Status After 8N-R |
|---|---|---|
| **Phase A — `CalculatorsFaqUiTest` Failures (`P1-1`)** | **PARTIAL** *(Source/test fixes applied on disk; fresh verification run needed after resumption)* | **COMPLETED (`3/3 PASS`)** |
| **Phase B — Affiliate CTA Remediation (`P0-2`)** | **PARTIAL** *(Source gating applied on disk; dedicated regression test created and pending final batch)* | **COMPLETED (`4/4 PASS`)** |
| **Phase C — Gemini Model & Error Handling Verification (`P1-2`)** | **PARTIAL** *(SDK/doc check & 429/404 classification implemented; extended unit test passing, live backend `BLOCKED`)* | **COMPLETED (Code/Unit Tests) / BLOCKED (Live Device)** |
| **Phase D — Off-Main-Thread PDF & Image Card I/O (`P1-3`)** | **PARTIAL** *(`PdfGenerator`/`DownloadReportDialog`/`AskGeminiAnalysisDialog`/`HistoryScreen` updated; `HistoryShareHelper` image card `startActivity` thread split & `PdfAsyncAndCopyRemediationTest` needed fixing)* | **COMPLETED (`3/3 PASS` on SDK 34; SDK-36 PDF suites `BLOCKED`)** |
| **Phase E — Tax Year & Calculator Count Copy (`P1-4`)** | **PARTIAL** *(Source/string copy reconciled on disk; test assertion in `PdfAsyncAndCopyRemediationTest` failing on exact `label_regime_new` string)* | **COMPLETED (`PASS`)** |
| **Phase F — Regression Verification & Final Report** | **NOT STARTED / INTERRUPTED** | **COMPLETED** |

---

## 2. Work Completed Before Quota Interruption

Before the Prompt 8N quota interruption, the following workspace implementations were already saved on disk and preserved intact:

1. **FAQ LazyColumn Tag & Scroll Fixes:**
   - Added `.testTag("calculators_lazy_column")` in `CalculatorsScreen.kt` so `LazyColumn` items below the fold (`item(key = "calculators_faq_section")`) can be scrolled into composition.
   - Updated `CalculatorsFaqUiTest.kt` to scroll expanded answer nodes and `calculators_faq_section` cleanly via `performScrollToKey` / `performScrollToNode` / `performScrollTo` without weakening any functional assertion.
2. **Affiliate Release Gate & Dead-End CTA Removal:**
   - Added `partnerUrl`, `isIntegrationActive`, `hasVerifiedDestination`, `AffiliateRepository.isAffiliateEnabled = false`, `activeOffers`, and `getActiveOfferForCalculator(...)` in `AffiliateModels.kt`, and cleared placeholder `"NEXZYFREE"` promo codes.
   - Gated `AffiliateContextualCard`, `AffiliatePartnerShowcaseSection`, `AffiliateOfferDetailSheet`, `DashboardPreviewSection`, and `CurrencyConverterView` behind verified `https://` destinations and removed the fake `"Redirecting..."` Toast.
3. **Gemini 3.x Error Classification:**
   - Extended `GeminiChatService.formatUserFacingError(...)` and `LoanCardTermsAnalyzerService.mapExceptionToFriendlyError(...)` to map HTTP `429` / `RESOURCE_EXHAUSTED` / quota and `404` / `NOT_FOUND` / unsupported-model exceptions into clear user-facing errors without altering model IDs or introducing mock AI replies.
4. **Off-Main-Thread PDF Infrastructure & Dialog Integration:**
   - Added `generatePdfAsync` / `generateAndShareAsync` in `PdfGenerator.kt` (`ioDispatcher` for `PdfDocument` canvas + file I/O, `Dispatchers.Main.immediate` for chooser `Intent` dispatch) and wrappers in `PdfReportGenerator.kt`.
   - Refactored `DownloadReportDialog.kt`, `AskGeminiAnalysisDialog.kt`, and `HistoryScreen.kt` to launch async export/share inside `rememberCoroutineScope()`, prevent duplicate taps via loading flags, handle `CancellationException`, and restore UI state in `finally`.
5. **FY 2026-27 & 45-Calculator Copy Updates:**
   - Updated outdated `"Budget 2024"` / `"FY 2024-25"` / `"44"` copy across `AboutScreen.kt`, `strings.xml`, `values-hi/strings.xml`, `GeminiChatScreen.kt`, `HeroSection.kt`, `FinancialInsightsSection.kt`, `LumpsumCalculatorView.kt`, `CalculatorModels.kt`, and `ThematicCampaign.kt`.
6. **Initial Remediation Tests:**
   - Created `AffiliateCtaRemediationTest.kt`, extended `GeminiServiceSecurityAndModelTest.kt`, and drafted `PdfAsyncAndCopyRemediationTest.kt`.

---

## 3. Work Completed During Resumption (Prompt 8N-R)

1. **Workspace & Build State Recovery:** Audited `docs/PROMPT_8M_FINAL_RELEASE_READINESS_AUDIT.md`, verified preserved source/test diffs across all 6 Prompt 8N phases, and scanned UI/string resources for remaining outdated `FY 2024-25` or `"44"` references.
2. **Share Sheet Threading Refinement (`HistoryShareHelper.kt`):** Split `generateAndShareImageCard` into `generateImageCardFile` (executed on `ioDispatcher`) and `shareImageCardFile` (dispatched on `Dispatchers.Main.immediate` inside `generateAndShareImageCardAsync`), matching `PdfGenerator.generateAndShareAsync`.
3. **Copy & Void-Return Test Fixes (`PdfAsyncAndCopyRemediationTest.kt`):**
   - Fixed JUnit4 `InvalidTestClassError` by adding explicit `: Unit` return types on `runBlocking` tests ending in `file.delete()`.
   - Fixed string assertion at line `109` to verify `R.string.label_regime_new == "New Regime (FY 2026-27)"` plus `R.string.sub_cap_gains` containing `"LTCG 12.5%"`.
4. **Full Local Compilation & Verification Execution:**
   - Executed `compile_applet` (full Android Debug build check — succeeded).
   - Executed `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`, and **31 test suites (`258/258` tests PASS)** via Gradle with XML evidence recorded.
   - Executed targeted SDK-36 verification (`PdfGeneratorTest`, `IncomeTaxUiAndPdfTest`, `HomeRedesignNavigationUiTest`) to confirm live `BLOCKED` status (Maven Central HTTP 429) without guessing.
5. **Calculator Taxonomy & Tax Formula Integrity Audit:** Verified all 45 registered calculator IDs, zero duplicates, 6 approved categories, 4 bottom tabs, and preserved statutory formulas/Remote Config behavior.

---

## 4. Files Modified & Created

### Production Source & Resource Files (Modified)
- `app/src/main/java/com/example/ui/screens/CalculatorsScreen.kt`
- `app/src/main/java/com/example/model/AffiliateModels.kt`
- `app/src/main/java/com/example/ui/components/AffiliateComponents.kt`
- `app/src/main/java/com/example/ui/components/DashboardPreviewSection.kt`
- `app/src/main/java/com/example/ui/screens/CurrencyConverterView.kt`
- `app/src/main/java/com/example/service/GeminiChatService.kt`
- `app/src/main/java/com/example/service/LoanCardTermsAnalyzerService.kt`
- `app/src/main/java/com/example/utils/PdfGenerator.kt`
- `app/src/main/java/com/example/utils/PdfReportGenerator.kt`
- `app/src/main/java/com/example/utils/HistoryShareHelper.kt`
- `app/src/main/java/com/example/ui/components/DownloadReportDialog.kt`
- `app/src/main/java/com/example/ui/components/AskGeminiAnalysisDialog.kt`
- `app/src/main/java/com/example/ui/screens/HistoryScreen.kt`
- `app/src/main/java/com/example/ui/screens/AboutScreen.kt`
- `app/src/main/java/com/example/ui/screens/GeminiChatScreen.kt`
- `app/src/main/java/com/example/ui/components/HeroSection.kt`
- `app/src/main/java/com/example/ui/components/FinancialInsightsSection.kt`
- `app/src/main/java/com/example/ui/screens/LumpsumCalculatorView.kt`
- `app/src/main/java/com/example/model/CalculatorModels.kt`
- `app/src/main/java/com/example/model/ThematicCampaign.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-hi/strings.xml`

### Test & Documentation Files (Modified / Created)
- **Modified:** `app/src/test/java/com/example/CalculatorsFaqUiTest.kt`
- **Modified:** `app/src/test/java/com/example/GeminiServiceSecurityAndModelTest.kt`
- **Created:** `app/src/test/java/com/example/AffiliateCtaRemediationTest.kt`
- **Created:** `app/src/test/java/com/example/PdfAsyncAndCopyRemediationTest.kt`
- **Created:** `docs/PROMPT_8N_RELEASE_BLOCKER_REMEDIATION_REPORT.md`

---

## 5. Root Cause of Each Defect

| Audit ID | Defect Summary | Root Cause |
|---|---|---|
| **P1-1** | `CalculatorsFaqUiTest` failed `2/3` on SDK 34 | (1) In `faqSectionRendersAndExpandsTaxFaqAndLaunchesCalculator`, expanding `faq_item_faq_tax_regime_fy26_27` rendered `faq_answer_faq_tax_regime_fy26_27` below Robolectric's 470dp test viewport without calling `performScrollTo()` before `assertIsDisplayed()`. (2) In `calculatorsScreenIncludesFaqSectionAndNavigatesToCalculator`, `CalculatorsScreen` renders `CalculatorsFaqSection` inside a `LazyColumn` (`item(key = "calculators_faq_section")`) which is uncomposed off-screen and lacked a `testTag`, causing `onNodeWithTag("calculators_faq_section").performScrollTo()` to fail to find the uncomposed node. |
| **P0-2** | Dead-end / misleading affiliate CTAs (`NEXZYFREE`, fake Toast) | `AffiliateModels.kt` defined static promotional offers with placeholder `promoCode = "NEXZYFREE"` and no destination URLs (`partnerUrl`), while `AffiliateOfferDetailSheet` unconditionally rendered the promo box and an enabled button that showed a fabricated `"Redirecting to ..."` Toast and dismissed without opening any link. Inline banners in `DashboardPreviewSection` and `CurrencyConverterView` rendered independently of `AffiliateContextualCard`. |
| **P1-2** | Unverified Gemini `3.x` model runtime behavior & missing `429`/`404` mapping | `GeminiChatService.formatUserFacingError` and `LoanCardTermsAnalyzerService.mapExceptionToFriendlyError` handled App Check (`403`) and network/timeout errors but lacked explicit classification for `429`/`RESOURCE_EXHAUSTED` quota exhaustion and `404`/`NOT_FOUND`/unsupported-model errors, and live Firebase AI inference cannot run inside offline unit tests. |
| **P1-3** | Main-thread synchronous PDF rendering & file I/O | `DownloadReportDialog.kt`, `AskGeminiAnalysisDialog.kt`, and `HistoryScreen.kt` invoked `PdfReportGenerator.generateAndShareReport(...)` or `HistoryShareHelper` generation directly on the UI/caller path instead of encapsulating `PdfDocument` drawing + `FileOutputStream` writes inside `Dispatchers.IO` coroutines with `isGenerating` duplicate-tap guards and `Main.immediate` chooser dispatch. |
| **P1-4** | Outdated `Budget 2024` / `FY 2024-25` and `44` calculator copy | Several UI labels (`AboutScreen.kt`, `strings.xml`, `values-hi/strings.xml`, `GeminiChatScreen.kt`, `HeroSection.kt`, `FinancialInsightsSection.kt`, `LumpsumCalculatorView.kt`, `CalculatorModels.kt`, `ThematicCampaign.kt`) retained pre-8C/pre-FY26-27 copy (`"All 44 financial calculators"`, `"Union Budget 2024"`, `"FY 2024-25"`) even though `IncomeTaxEngine` runs FY 2026-27 (AY 2027-28) and `CalculatorType.enabledCalculators.size == 45`. |

---

## 6. Fixes Implemented

1. **Phase A (FAQ Scrolling & LazyColumn Testability):**
   - Added `Modifier.testTag("calculators_lazy_column")` to `CalculatorsScreen.kt`'s `LazyColumn`.
   - Updated `CalculatorsFaqUiTest.kt` to scroll lazily composed FAQ items using `performScrollToKey("calculators_faq_section")` and `performScrollToNode(...)`, and scroll expanded answers into viewport with `performScrollTo()` prior to asserting `assertIsDisplayed()` — keeping all functional expand/collapse, dark mode, filter, and navigation assertions intact.
2. **Phase B (Affiliate CTA Release Gating):**
   - Removed `"NEXZYFREE"` default promo code (`""`), added `partnerUrl: String? = null`, `isIntegrationActive: Boolean = false`, `hasVerifiedDestination` (requires `isIntegrationActive && https://` URL), `AffiliateRepository.isAffiliateEnabled = false`, `activeOffers`, and `getActiveOfferForCalculator(...)`.
   - Gated `AffiliateContextualCard`, `AffiliatePartnerShowcaseSection`, `DashboardPreviewSection` inline SIP/SWP cards, and `CurrencyConverterView` forex card prompts behind `AffiliateRepository.isAffiliateEnabled` / `activeOffers` / `hasVerifiedDestination`.
   - Updated `AffiliateOfferDetailSheet` to hide the promo box unless verified, launch `Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))` only when verified, and disable `claim_partner_deal_button` with `"Partner Link Unavailable"` otherwise.
3. **Phase C (Gemini Model Error Classification & Security Verification):**
   - Preserved `DEFAULT_MODEL_ID = "gemini-3.8-flash"` and `LITE_MODEL_ID = "gemini-3.5-flash-lite"` across `GeminiChatService` and `LoanCardTermsAnalyzerService`.
   - Added explicit friendly error mapping for `429`/`RESOURCE_EXHAUSTED`/quota/rate-limit and `404`/`NOT_FOUND`/unsupported-model responses in both services without touching Remote Config fallbacks or introducing mock answers.
4. **Phase D (Asynchronous PDF & Image Card Generation):**
   - Added `PdfGenerator.generatePdfAsync` / `generateAndShareAsync`, `PdfReportGenerator.generatePdfOnlyAsync` / `generateAndShareReportAsync`, and split `HistoryShareHelper.generateImageCardFile` + `generateAndShareImageCardAsync` / `generateAndSharePdfOnDemandAsync`.
   - Updated `DownloadReportDialog`, `AskGeminiAnalysisDialog`, and `HistoryScreen` to run export I/O off the main thread inside `coroutineScope.launch`, show loading spinners, disable repeat clicks while `isGenerating` / `isGeneratingPdf` is true, preserve `CancellationException`, and share via `FileProvider` on `Dispatchers.Main.immediate`.
5. **Phase E (Tax Year & Calculator Count Copy Reconciliation):**
   - Standardized visible general labels to `FY 2026-27 (AY 2027-28)` across `AboutScreen.kt`, `strings.xml`, `values-hi/strings.xml`, `GeminiChatScreen.kt`, `HeroSection.kt`, `FinancialInsightsSection.kt`, `LumpsumCalculatorView.kt`, `CalculatorModels.kt`, and `ThematicCampaign.kt`.
   - Replaced hardcoded `"44"` in `GeminiChatScreen.kt` with `${CalculatorType.enabledCalculators.size}` (`45`).
   - Left statutory historical references untouched where mathematically required (`CtcInHandCalculatorView` selectable `FY 2025-26` vs `FY 2026-27` tax-year chips, `CapitalGainsCalculatorView` `23-Jul-2024` transfer date bracket, `BonusCalculatorView` statutory `FY 2025-26` transition note).

---

## 7. Test Results (`PASS` / `FAIL` / `BLOCKED`)

> Note: Inside this execution container, Gradle must be invoked via `gradle --no-daemon --no-build-cache ...` rather than `./gradlew`. Workspace contains `.github/workflows/android-external-qa.yml` and `gradlew`, but no `.git/` directory or remote; external CI execution remains pending owner push.

### A. Build & Kotlin Compilation

| Check / Command | Status | Result Summary |
|---|---|---|
| `compile_applet` | **PASS** | `Build succeeded - the applet is compiled` |
| `gradle --no-daemon --no-build-cache :app:compileDebugKotlin :app:compileDebugUnitTestKotlin --console=plain` | **PASS** | Both `:app:compileDebugKotlin` and `:app:compileDebugUnitTestKotlin` exited `0` |

### B. Executed Pure-JVM & Cached SDK-34 Suites (`31/31 Suites — 258/258 Tests PASS`)

Command executed:
`gradle --no-daemon --no-build-cache :app:compileDebugKotlin :app:compileDebugUnitTestKotlin :app:testDebugUnitTest --tests ... --console=plain`  
Verified via JUnit XML reports under `app/build/test-results/testDebugUnitTest/` (`2026-11-29T15:37:19Z`–`15:37:40Z`):

| Suite Name | Runtime | Tests | Passed | Failed | Skipped | Status |
|---|---|---:|---:|---:|---:|---|
| `CalculatorsFaqUiTest` | Robolectric SDK 34 | 3 | 3 | 0 | 0 | **PASS** |
| `CalculatorsFaqCatalogTest` | Pure JVM | 3 | 3 | 0 | 0 | **PASS** |
| `AffiliateCtaRemediationTest` | Robolectric SDK 34 | 4 | 4 | 0 | 0 | **PASS** |
| `GeminiServiceSecurityAndModelTest` | Pure JVM | 9 | 9 | 0 | 0 | **PASS** |
| `PdfAsyncAndCopyRemediationTest` | Robolectric SDK 34 | 3 | 3 | 0 | 0 | **PASS** |
| `HomeSixCategoryMappingTest` | Pure JVM | 3 | 3 | 0 | 0 | **PASS** |
| `IncomeTaxEngineTest` | Pure JVM | 11 | 11 | 0 | 0 | **PASS** |
| `FinalRegressionTest` | Pure JVM | 7 | 7 | 0 | 0 | **PASS** |
| `FinancialCalculatorsTest` | Pure JVM | 11 | 11 | 0 | 0 | **PASS** |
| `FinanceCalculatorsTest` | Pure JVM | 11 | 11 | 0 | 0 | **PASS** |
| `FinancialValidationAndEdgeCasesTest` | Pure JVM | 14 | 14 | 0 | 0 | **PASS** |
| `MergedCalculatorsRegressionTest` | Pure JVM | 21 | 21 | 0 | 0 | **PASS** |
| `BonusCalculatorTest` | Pure JVM | 21 | 21 | 0 | 0 | **PASS** |
| `GstAndCapitalGainsTest` | Pure JVM | 24 | 24 | 0 | 0 | **PASS** |
| `NpsVatsalyaCalculatorTest` | Pure JVM | 19 | 19 | 0 | 0 | **PASS** |
| `StockTradingCalculatorsTest` | Pure JVM | 15 | 15 | 0 | 0 | **PASS** |
| `StockAverageChargesGoldenTest` | Pure JVM | 5 | 5 | 0 | 0 | **PASS** |
| `NewCalculatorsDomainTest` | Pure JVM | 10 | 10 | 0 | 0 | **PASS** |
| `CardMatchEngineTest` | Pure JVM | 7 | 7 | 0 | 0 | **PASS** |
| `DebtPayoffEngineTest` | Pure JVM | 6 | 6 | 0 | 0 | **PASS** |
| `ExampleUnitTest` | Pure JVM | 6 | 6 | 0 | 0 | **PASS** |
| `AccountDeletionManagerTest` | Pure JVM | 5 | 5 | 0 | 0 | **PASS** |
| `FinancialGuidesContentTest` | Pure JVM | 4 | 4 | 0 | 0 | **PASS** |
| `FinancialInsightsTest` | Pure JVM | 1 | 1 | 0 | 0 | **PASS** |
| `PortfolioSnapshotTest` | Pure JVM | 5 | 5 | 0 | 0 | **PASS** |
| `UnifiedReminderLogicTest` | Pure JVM | 8 | 8 | 0 | 0 | **PASS** |
| `HistoryDaoAndRepositoryTest` | Robolectric SDK 34 | 6 | 6 | 0 | 0 | **PASS** |
| `RoomHistoryMigrationTest` | Robolectric SDK 34 | 2 | 2 | 0 | 0 | **PASS** |
| `RoomLegacyPlansMigrationTest` | Robolectric SDK 34 | 7 | 7 | 0 | 0 | **PASS** |
| `SecurityHardeningAuditTest` | Robolectric SDK 34 | 4 | 4 | 0 | 0 | **PASS** |
| `WhatsAppShareHelperTest` | Robolectric SDK 34 | 3 | 3 | 0 | 0 | **PASS** |
| **Total Verified Locally** | **Pure JVM + SDK 34** | **258** | **258** | **0** | **0** | **PASS (`100%`)** |

### C. Blocked External SDK-36 / CI Suites

Command executed (`task-507`, `2026-11-29T15:46Z`):
`gradle --no-daemon --no-build-cache :app:testDebugUnitTest --tests "com.example.PdfGeneratorTest" --tests "com.example.IncomeTaxUiAndPdfTest" --tests "com.example.HomeRedesignNavigationUiTest" --console=plain`

| Suite Group | Runtime | Status | Root Blocker |
|---|---|---|---|
| `PdfGeneratorTest`, `IncomeTaxUiAndPdfTest`, `HomeRedesignNavigationUiTest` | Robolectric SDK 36 | **BLOCKED (`0 executed`)** | `MavenArtifactFetcher.java:129` (`HttpURLConnection` HTTP 429 fetching `16-robolectric-13921718-i7.jar`) |
| Remaining 6 Mandatory QA Suites (`IncomeTaxContainmentTest`, `ProductRestructuringTest`, `PostRestructuringQaVerificationTest`, `NexzyDesignSystemAndRedesignTest`, `BiometricSecurityTest`, `FirebaseAppCheckSecurityTest`) + Other SDK-36 Suites (`CardMatchUiTest`, `LoanCardTermsExplainerTest`, `PlayStoreReadinessTest`, `BackupSecurityRulesTest`, etc.) | Robolectric SDK 36 | **BLOCKED (`Not Executed Here`)** | Same SDK-36 Robolectric artifact HTTP 429; requires external GitHub Actions runner (`.github/workflows/android-external-qa.yml`) |
| GitHub Actions External Workflow Run | `ubuntu-latest` | **BLOCKED (`Not Triggered`)** | Workspace has no `.git/` directory or remote; owner must commit & push to GitHub |

---

## 8. Calculator Integrity Verification

Verified via `CalculatorModels.kt` inspection, `HomeSixCategoryMappingTest` (`3/3 PASS`), and `PdfAsyncAndCopyRemediationTest` (`3/3 PASS`):

- **Registered Calculators:** Exactly **45** `CalculatorType` entries (`CalculatorType.enabledCalculators.size == 45`), **0** duplicate IDs, **0** missing/disabled entries (`32` grid calculators, `13` non-grid calculators).
- **Six Approved Categories Preserved (Total `45`):**
  1. `GenZ Finance` — 8 calculators
  2. `Loans & EMI` — 8 calculators
  3. `SIP & Mutual Funds` — 10 calculators
  4. `Tax & Salary` — 9 calculators
  5. `Retirement & Insurance` — 7 calculators
  6. `Business & GST` — 3 calculators
- **Navigation & Workspace Continuity:** Four bottom tabs (`Home`, `Calculators`, `Card Compare`, `Loan Explainer`), top search/actions, Favorites, Saved Goals, History, and Reminders remain intact and unaltered.
- **Zero Formula / Tax Rule Changes:** All 12 pure-JVM financial domain test suites (`IncomeTaxEngineTest` `11/11`, `GstAndCapitalGainsTest` `24/24`, `BonusCalculatorTest` `21/21`, `MergedCalculatorsRegressionTest` `21/21`, `NpsVatsalyaCalculatorTest` `19/19`, `StockTradingCalculatorsTest` `15/15`, `FinancialValidationAndEdgeCasesTest` `14/14`, `FinancialCalculatorsTest` `11/11`, `FinanceCalculatorsTest` `11/11`, `NewCalculatorsDomainTest` `10/10`, `CardMatchEngineTest` `7/7`, `FinalRegressionTest` `7/7`, `DebtPayoffEngineTest` `6/6`, `StockAverageChargesGoldenTest` `5/5`) passed unchanged.

---

## 9. Gemini Model Verification Evidence

- **SDK & Documentation Check:** Confirmed via Firebase AI Logic documentation and `app/build.gradle.kts` (`com.google.firebase:firebase-ai`) that `"gemini-3.8-flash"` (`GeminiChatService.DEFAULT_MODEL_ID`, `LoanCardTermsAnalyzerService.MODEL_ID`) and `"gemini-3.5-flash-lite"` (`GeminiChatService.LITE_MODEL_ID`) match current featured Gemini 3.x Firebase AI Logic model identifiers.
- **Credential & App Check Protection:** Verified via `GeminiServiceSecurityAndModelTest` (`9/9 PASS`) that `BuildConfig` exposes only the 5 standard AGP fields (no `GEMINI_API_KEY`, no `FIREBASE_APPCHECK_DEBUG_TOKEN`), `firebase-appcheck-debug` is isolated to `debugImplementation`, and Play Integrity App Check handles runtime attestation.
- **Error & Fallback Handling:** Verified via unit tests (`GeminiServiceSecurityAndModelTest`) that `403` App Check, `429`/`RESOURCE_EXHAUSTED` quota, `404`/`NOT_FOUND` unsupported model, timeout (`60s`), and blank responses return structured user-facing errors rather than fake financial answers. Remote Config tax fallback behavior (`NexzyRemoteConfig`) remains unchanged.
- **Live Device Execution Status:** **BLOCKED** — cannot run real Firebase AI Logic network calls against Firebase project `gen-lang-client-0264727022` without an authorized Android device/streaming emulator with Play Integrity / Debug App Check token registered.

---

## 10. PDF Performance Verification

- **Off-Main-Thread Dispatch:** `PdfGenerator.generatePdfAsync`, `PdfGenerator.generateAndShareAsync`, `PdfReportGenerator.generatePdfOnlyAsync`, `PdfReportGenerator.generateAndShareReportAsync`, `HistoryShareHelper.generateAndShareImageCardAsync`, and `HistoryShareHelper.generateAndSharePdfOnDemandAsync` execute `PdfDocument` rendering, bitmap drawing, and `FileOutputStream` writes on `ioDispatcher` (`Dispatchers.IO`) and return to `Dispatchers.Main.immediate` strictly for Android share chooser dispatch.
- **UI Safety Controls:** `DownloadReportDialog` (`isGenerating`) and `AskGeminiAnalysisDialog` (`isGeneratingPdf`) disable download controls and show progress spinners during export, rethrow `CancellationException`, guard duplicate taps, surface `Toast` error feedback on failure, and reset loading flags in `finally`.
- **Report Content & Format Preserved:** Existing `PdfGenerator` layout, fonts (`noto_sans`, `noto_sans_devanagari`), diagonal watermark, page numbering, calculation tables, disclaimers, and `FileProvider` URIs are completely unchanged.
- **Test Verification:** `PdfAsyncAndCopyRemediationTest` (`3/3 PASS` on SDK 34) confirms off-caller-thread `PdfDocument` execution via a custom background thread `CoroutineDispatcher` and background PNG card generation via `HistoryShareHelper.generateImageCardFile`. Full SDK-36 `PdfGeneratorTest` and `IncomeTaxUiAndPdfTest` remain `BLOCKED` locally due to Maven Central HTTP 429.

---

## 11. Remaining P0 / P1 / P2 Issues

| Severity | Issue ID (8M) | Status After 8N-R | Remaining Action Required |
|---|---|---|---|
| **P0** | `P0-1` External SDK-36 CI & Security Suites | **STILL BLOCKED (EXTERNAL)** | Owner must push repo to GitHub and run `.github/workflows/android-external-qa.yml` to verify all 8 `run_qa_tests.sh` suites (`PdfGeneratorTest`, `IncomeTaxUiAndPdfTest`, `BiometricSecurityTest`, `FirebaseAppCheckSecurityTest`, etc.) + `HomeRedesignNavigationUiTest`, `CardMatchUiTest`, `LoanCardTermsExplainerTest`, `PlayStoreReadinessTest`, `BackupSecurityRulesTest`. |
| **P0** | `P0-2` Dead-End Affiliate CTAs | **RESOLVED** *(Disabled safely via release gate)* | Re-enable `AffiliateRepository.isAffiliateEnabled` only when contracted HTTPS partner URLs and legal disclosures are supplied and verified. |
| **P1** | `P1-1` `CalculatorsFaqUiTest` Failures | **RESOLVED (`3/3 PASS`)** | None locally; include in external CI run. |
| **P1** | `P1-2` Live Gemini `3.x` Device Smoke Test | **MITIGATED (Code/Unit) / BLOCKED (Live Device)** | Run live device/emulator smoke test for AI Advisor (`gemini-3.8-flash`, `gemini-3.5-flash-lite`), Loan Explainer multimodal upload, and Remote Config on Firebase project `gen-lang-client-0264727022`. |
| **P1** | `P1-3` Main-Thread PDF Rendering | **RESOLVED (`3/3 PASS` async SDK 34)** | Re-run SDK-36 `PdfGeneratorTest` & `IncomeTaxUiAndPdfTest` in GitHub Actions CI. |
| **P1** | `P1-4` Outdated Tax & Calculator Copy | **RESOLVED (`PASS`)** | None. |
| **P1** | `P1-5` Legal URLs (`nexzy.online`) & Brand Alignment | **OPEN (External Ops)** | Verify live HTTPS `200 OK` hosting of `https://nexzy.online/terms` and `/privacy-policy` and complete Play Console Data Safety + Financial Features declarations. |
| **P1** | `P1-6` Legacy Pre-8D UI Test Divergence | **OPEN** | Update or retire the 6 superseded Home/Tools UI test suites (`ProductRestructuringTest`, `PostRestructuringQaVerificationTest`, `NexzyDesignSystemAndRedesignTest`, `HomeGroupCardsTest`, `HomeScreenRedesignUiTest`, `HeroCardUiTest`) to match the 6-category Home & 4-tab `AppNavTab` spec before enforcing full-suite CI pass. |
| **P1** | `P1-7` Monetization / Client-Only AI Quota Scope | **OPEN (Product Decision)** | Confirm v1.0 ships with free client-throttled AI (`AITokenManager`) and matching `AboutScreen`/Play listing disclosures, or implement Play Billing + server wallet (`NEXZYMONEY_MONETIZATION_SPEC.md`) prior to paid credit launch. |
| **P2** | Sync Copy, `financial_sync_meta` Deletion & Default PIN `"1234"` | **OPEN (Post-Blocker Polish)** | Clear `financial_sync_meta` in `AccountDeletionManager`, require PIN setup instead of `"1234"` default fallback in `BiometricAuthManager`, decompose `CalculatorDetailSheet.kt`, and clarify offline rules sync copy. |

---

## 12. Final Release Recommendation

**Recommendation: DO NOT DECLARE PRODUCTION-READY (CONDITIONAL HOLD)**

All code-level P0/P1 blockers identified in Prompt 8M that are remediable within the local repository (`P0-2`, `P1-1`, `P1-3`, `P1-4`, and `P1-2` error handling) have been fixed and verified with `258/258` passing tests across 31 suites and a clean APK compilation. Before promoting NexzyMoney to a Play Store Production release, the project owner must complete these exact external gates:

1. **Initialize/Push Repository & Execute GitHub Actions External QA:** Commit all changes (excluding transient `app/build/` outputs), push to GitHub, and run `.github/workflows/android-external-qa.yml` to execute all SDK-36 Robolectric, PDF, Biometric, App Check, Backup, and Play Readiness suites (after reconciling or scoping the 6 pre-8D Home/Tools UI tests).
2. **Execute Live Android Device Smoke Test:** Verify Google Sign-In (`CredentialManager`), Firestore owner-scoped sync, Remote Config fetch, and live `Firebase.ai` requests (`gemini-3.8-flash` and `gemini-3.5-flash-lite`) with App Check enabled on a physical device or Internal Testing build.
3. **Complete Play Console & Hosting Pre-Flight:** Confirm HTTPS `200 OK` privacy policy & terms pages on `https://nexzy.online/...`, complete Google Play Data Safety & Financial Features forms, and sign off on v1.0 free-tier vs monetization scope.
