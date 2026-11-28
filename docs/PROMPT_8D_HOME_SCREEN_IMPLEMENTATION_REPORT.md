# Prompt 8D & 8D.1 — Home Screen Six-Category Redesign Implementation & Recovery Report

**Status:** Kotlin Compilation & Build **PASS** (`compile_applet`, `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`); Pure-JVM & SDK-34 Regression Suites **PASS** (**243/243 across 27 suites**, re-verified **51/51 across 8 suites** after final test/import cleanup); SDK-36 Compose/Robolectric UI Runtime **BLOCKED** by Container Maven Central HTTP 429  
**Date:** 2026-11-28  

---

## 1. Prompt 8D.1 Recovery Summary & Verified Fixes

During Prompt 8D.1 recovery inspection across the eight Prompt 8D deliverables plus dependent UI components:

1. **Verified & Fixed Compilation Blocker (`app/src/main/java/com/example/ui/components/GroupCard.kt`):**
   - `:app:compileDebugKotlin` failed with `GroupCard.kt:473:48 Unresolved reference 'icon'`.
   - **Root Cause:** An abandoned draft (`HomeExploreCategoriesSection` and `HomeCategoryGridCard`, lines 296–520) remained in `GroupCard.kt` referencing `HomeCalculatorCategory.icon` (a property that does not exist on `HomeCalculatorCategory`), superseded by `ExploreCategory` and `HomeExploreCalculatorsSection` in `HomeCategoryGrid.kt`.
   - **Fix:** Removed the unused `HomeExploreCategoriesSection` and `HomeCategoryGridCard` draft functions and unused imports from `GroupCard.kt`, preserving `resolveCategoryAccentColors`, `GroupCard`, and `HomeGroupGridTile` intact.
2. **Removed Unused Imports (`app/src/main/java/com/example/ui/screens/HomeScreen.kt`):**
   - Removed unused `HomeCalculatorCategory` and `HomeCategoryAccent` imports left over after replacing the legacy 7-group cards with `HomeExploreCalculatorsSection`.
3. **Hardened Compose Test Reliability (`app/src/test/java/com/example/HomeRedesignNavigationUiTest.kt`):**
   - Updated `explore_category_chip_business_gst` interaction to call `.performScrollTo().performClick()` (chip sits in a `horizontalScroll` row).
   - Scrolled `home_main_lazy_column` to `home_hero_card` before measuring `home_hero_insight_box` vs `home_explore_calculators_heading`, and to `home_goals_plans_snapshot` before measuring `home_category_grid` vs `home_goals_plans_snapshot`, preventing `LazyColumn` virtualization misses when asserting vertical order.

No Gradle, AGP, Kotlin, Android SDK, Robolectric, dependency versions, financial formulas, tax rules, or existing test assertions were modified.

---

## 2. Files Modified & Created

| File Path | Action | Responsibility |
|---|---|---|
| `app/src/main/java/com/example/model/CalculatorModels.kt` | Modified | Added `ExploreCategory` enum (6 approved categories in exact order), `CalculatorType.exploreCategory`, `orderedForExploreCategory(...)`, and `groupedForSixCategories(...)`. Preserved all 45 `CalculatorType` IDs/flags, `HomeCalculatorCategory`, and `ToolsGroupCategory`. |
| `app/src/main/java/com/example/ui/components/HomeCategoryGrid.kt` | Created | Implemented `HomeExploreCalculatorsSection` ("Explore Calculators" heading, "View All (45)" CTA) and `HomeExploreCategoryCard` in a 2-column × 3-row `IntrinsicSize.Max` grid (`home_category_card_${category.id}`). |
| `app/src/main/java/com/example/ui/components/GroupCard.kt` | Fixed (8D.1) | Removed dead/broken draft `HomeExploreCategoriesSection` & `HomeCategoryGridCard`; preserved `resolveCategoryAccentColors`, `GroupCard`, and `HomeGroupGridTile`. |
| `app/src/main/java/com/example/ui/screens/HomeScreen.kt` | Modified | Placed `HomeExploreCalculatorsSection` immediately below the Daily Financial Insight banner (`home_hero_card` / `home_hero_insight_box`) and immediately above `Saved Goals & Plans` (`home_goals_plans_snapshot`); moved recent strip & utility chips (`Favorites`, `Reminders`, `Guides`, `Ask AI`, `About`) below `Saved Goals & Plans`; wired `onOpenCategory: (ExploreCategory) -> Unit`. |
| `app/src/main/java/com/example/ui/screens/CalculatorsScreen.kt` | Modified | Added `initialSixCategory: ExploreCategory?`, unified category filter chips around the 6 `ExploreCategory` buckets + `All (45)` + `★ Favorites` + Campaigns, and grouped default view into 6 `ExploreCategory` sections. |
| `app/src/main/java/com/example/ui/components/TopNavBar.kt` | Modified | Updated `AppNavTab` titles (`Calculators`, `Card Compare`, `Loan Explainer`) and updated `visibleTabs` quick-utility bar so `My Money` remains accessible alongside `Reminders`, `SIP Calculator`, `FIRE Calc`, `Loan EMI`, `Guides`, `AI Advisor`, and `About`. |
| `app/src/main/java/com/example/MainActivity.kt` | Modified | Updated primary navigation (`NavigationRail` and bottom `NavigationBar`) to the 4 approved tabs (`Home`, `Calculators`, `Card Compare`, `Loan Explainer`), added `activeExploreCategory` state, and wired Home category taps to pre-filter `CalculatorsScreen`. |
| `app/src/test/java/com/example/HomeSixCategoryMappingTest.kt` | Created | Pure-JVM unit tests verifying the 6 categories, exact order, exact calculator counts (`8+8+10+9+7+3=45`), exact per-category tool ordering, `ONE_CRORE_GOAL` mapping, absence of `50/30/20`, and `AppNavTab` titles. |
| `app/src/test/java/com/example/HomeRedesignNavigationUiTest.kt` | Created | Robolectric `@Config(sdk = [36])` Compose UI test verifying Home 2×3 layout bounds between Insight and Saved Goals & Plans, 4-tab bottom navigation, category tap filtering, `360dp`/`393dp`/`412dp` widths, Dark mode, and `1.35f` font scale. |

---

## 3. Approved Six-Category Mapping & Exact Calculator Counts

| Order | `ExploreCategory` (`id`) | UI Title | Count | Exact Ordered `CalculatorType` Entries |
|---:|---|---|---:|---|
| 1 | `GENZ_FINANCE` (`genz_finance`) | **GenZ Finance** | **8** | `ONE_CRORE_GOAL`, `CROREPATI_SIP`, `SAVINGS_GOAL_TRACKER`, `HEALTH_SCORE`, `RULE_OF_72_114`, `CURRENCY_CONVERTER`, `RENT_VS_BUY`, `SAVED_PLANS` |
| 2 | `LOANS_EMI` (`loans_emi`) | **Loans & EMI** | **8** | `HOME_LOAN_EMI`, `PERSONAL_LOAN`, `CAR_LOAN`, `LOAN_PREPAYMENT`, `LOAN_SWITCH`, `DEBT_AVALANCHE_SNOWBALL`, `GOLD_LOAN`, `EMI_REMINDER` |
| 3 | `SIP_MUTUAL_FUNDS` (`sip_mutual_funds`) | **SIP & Mutual Funds** | **10** | `SIP`, `STEP_UP_SIP`, `SWP`, `LUMPSUM`, `CAGR`, `FD`, `RD`, `STOCK_AVERAGE`, `STOCK_PROFIT_LOSS`, `DIVIDEND_INCOME` |
| 4 | `TAX_SALARY` (`tax_salary`) | **Tax & Salary** | **9** | `INCOME_TAX`, `HRA`, `CAPITAL_GAINS`, `CRYPTO_TAX`, `CTC_INHAND`, `SALARY_HIKE`, `JOB_OFFER_COMPARE`, `GRATUITY`, `BONUS` |
| 5 | `RETIREMENT_INSURANCE` (`retirement_insurance`) | **Retirement & Insurance** | **7** | `RETIREMENT`, `FIRE_ENGINE`, `NPS`, `NPS_VATSALYA`, `EPF`, `PPF`, `SSY` |
| 6 | `BUSINESS_GST` (`business_gst`) | **Business & GST** | **3** | `GST`, `GOLD_JEWELLERY`, `STOCK_BROKERAGE` |
| **Total** | **6 Categories** | — | **45** | **100% of registered `CalculatorType` entries** |

---

## 4. Confirmation of All 45 Calculator IDs & Invariants

Verified by `HomeSixCategoryMappingTest` (`3/3 PASS`), `FinalRegressionTest` (`7/7 PASS`), and `StockTradingCalculatorsTest` (`15/15 PASS`):

- **Total `CalculatorType` entries:** `45` (unchanged; zero added, removed, renamed, duplicated, or disabled).
- **Release-enabled (`isReleaseEnabled = true`):** `45`.
- **Grid calculators (`isGridCalculator = true`):** `32`.
- **Non-grid / consolidated calculators (`isGridCalculator = false`):** `13`.
- **₹1 Crore Goal ID:** `CalculatorType.ONE_CRORE_GOAL` (`.id = "one_crore"`) mapped under `ExploreCategory.GENZ_FINANCE`.
- **No invented `50/30/20` calculator:** Verified absent from `CalculatorType`.
- **Financial & tax calculation formulas:** Untouched (`IncomeTaxEngineTest` `11/11 PASS`).

---

## 5. Layout, Navigation, Theme & Feature Preservation Verification

- **Home Vertical Ordering (`HomeScreen.kt`):**
  1. Compact branded header (`home_compact_header` with expandable search, Cloud Sync, Security, Profile/Settings)
  2. `HomeCompactHeroBanner` containing **Daily Financial Insight** (`home_hero_card` / `home_hero_insight_box`)
  3. **`HomeExploreCalculatorsSection`** (`home_explore_calculators_section`) with `"Explore Calculators"` heading, `"View All (45)"`, and responsive **2-column × 3-row** `IntrinsicSize.Max` grid of the 6 category cards (`home_category_grid`)
  4. **`HomeGoalsAndPlansSnapshotCard`** (`Saved Goals & Plans`, `home_goals_plans_snapshot`)
  5. `HomeRecentAndPopularStrip` (`Recently Used` / `Popular Calculators`), utility chips (`Favorites`, `Reminders`, `Guides`, `Ask AI`, `About`), and footer.
- **Calculators Tab (`CalculatorsScreen.kt`):**
  - Exposes the exact same 6 `ExploreCategory` filter chips (`explore_category_chip_${category.id}`) and 6 grouped grid sections (`explore_group_section_${group.id}`).
  - Tapping any Home category card navigates to `AppNavTab.CALCULATORS` with `initialSixCategory` pre-selected.
- **Four Primary Navigation Tabs (`MainActivity.kt`, `TopNavBar.kt`):**
  - Bottom `NavigationBar` (compact/medium) and `NavigationRail` (`>= 840.dp`): **`Home`**, **`Calculators`**, **`Card Compare`**, **`Loan Explainer`**.
- **Existing Features Preserved:**
  - **My Money (Goals, Saved Plans, History, Settings):** Reachable from Home `Saved Goals & Plans` card (`My Money` / `Plans`), Home header profile/settings button, Home `My History`, and `TopNavBar` `MY_MONEY` chip & profile button.
  - **Favorites & Reminders:** Reachable from Home utility chips (`home_favorites_shortcut`, `home_reminders_shortcut`), `CalculatorsScreen` `★ Favorites` filter chip, and `TopNavBar` `REMINDERS` chip.
  - **Deep Links & Back Stack:** `initialCalculatorId` (`"reminders"`, `"emi_reminder"`, `"income_tax"`, etc.) and `BackHandler` behavior in `MainActivity.kt` preserved intact.
- **Light/Dark Theme & Responsiveness (Code-Verified; Runtime Pending Unthrottled SDK-36 Runner):**
  - Both `HomeCategoryGrid.kt` and `CalculatorsScreen.kt` use `MaterialTheme.colorScheme`, `LocalIsDarkTheme`, `resolveCategoryAccentColors(...)`, `BoxWithConstraints` compact padding (`< 380.dp`), `widthIn(max = 720.dp / 840.dp)`, `IntrinsicSize.Max` equal-height card rows, `>= 48.dp` touch targets, `TextOverflow.Ellipsis`, and `maxLines = 2` to support `360dp`/`393dp`/`412dp` widths and `1.35x` font scale in both Light and Dark themes.

---

## 6. Build Verification Results

> **Environment Note:** Workspace execution guidelines mandate invoking `gradle` directly instead of `./gradlew` (the wrapper script fails in this container). Commands were executed with `--no-daemon --no-build-cache` to avoid a pre-existing Gradle build-cache packing `IOException`.

| Command / Tool | Outcome | Notes |
|---|---|---|
| `compile_applet` | **PASS** | `Build succeeded - the applet is compiled` (after final `GroupCard.kt` & `HomeScreen.kt` edits) |
| `gradle --no-daemon --no-build-cache :app:compileDebugKotlin :app:compileDebugUnitTestKotlin --console=plain` | **PASS** | `BUILD SUCCESSFUL` — 0 compilation errors across all main & test sources |

---

## 7. Unit & UI Test Results (Strict PASS / FAIL / BLOCKED Classification)

### A. Final Post-Edit Verification Run (`8` Targeted Suites)
Command:
`gradle --no-daemon --no-build-cache :app:compileDebugKotlin :app:compileDebugUnitTestKotlin :app:testDebugUnitTest --tests "com.example.HomeSixCategoryMappingTest" --tests "com.example.FinalRegressionTest" --tests "com.example.IncomeTaxEngineTest" --tests "com.example.StockTradingCalculatorsTest" --tests "com.example.WhatsAppShareHelperTest" --tests "com.example.SecurityHardeningAuditTest" --tests "com.example.RoomHistoryMigrationTest" --tests "com.example.HistoryDaoAndRepositoryTest" --console=plain`

| Suite | Environment | Executed | Passed | Failed | Skipped | Status |
|---|---|---:|---:|---:|---:|---|
| `HomeSixCategoryMappingTest` | Pure JVM | 3 | 3 | 0 | 0 | **PASS** |
| `FinalRegressionTest` | Pure JVM | 7 | 7 | 0 | 0 | **PASS** |
| `IncomeTaxEngineTest` | Pure JVM | 11 | 11 | 0 | 0 | **PASS** |
| `StockTradingCalculatorsTest` | Pure JVM | 15 | 15 | 0 | 0 | **PASS** |
| `WhatsAppShareHelperTest` | Robolectric SDK 34 | 3 | 3 | 0 | 0 | **PASS** |
| `SecurityHardeningAuditTest` | Robolectric SDK 34 | 4 | 4 | 0 | 0 | **PASS** |
| `RoomHistoryMigrationTest` | Robolectric SDK 34 | 2 | 2 | 0 | 0 | **PASS** |
| `HistoryDaoAndRepositoryTest` | Robolectric SDK 34 | 6 | 6 | 0 | 0 | **PASS** |
| **Subtotal** | — | **51** | **51** | **0** | **0** | **PASS** |

### B. Broad Pure-JVM + Cached SDK-34 Regression Run (`27` Suites, Post-`GroupCard.kt` Fix)
All **27** pure-JVM & cached SDK-34 suites passed (**243/243 tests**, `0` failures, `0` skipped):
- `AccountDeletionManagerTest` (`5/5 PASS`)
- `BonusCalculatorTest` (`21/21 PASS`)
- `CardMatchEngineTest` (`7/7 PASS`)
- `DebtPayoffEngineTest` (`6/6 PASS`)
- `ExampleUnitTest` (`6/6 PASS`)
- `FinalRegressionTest` (`7/7 PASS`)
- `FinanceCalculatorsTest` (`11/11 PASS`)
- `FinancialCalculatorsTest` (`11/11 PASS`)
- `FinancialGuidesContentTest` (`4/4 PASS`)
- `FinancialInsightsTest` (`1/1 PASS`)
- `FinancialValidationAndEdgeCasesTest` (`14/14 PASS`)
- `GeminiServiceSecurityAndModelTest` (`7/7 PASS`)
- `GstAndCapitalGainsTest` (`24/24 PASS`)
- `HistoryDaoAndRepositoryTest` (`6/6 PASS`)
- `HomeSixCategoryMappingTest` (`3/3 PASS`)
- `IncomeTaxEngineTest` (`11/11 PASS`)
- `MergedCalculatorsRegressionTest` (`21/21 PASS`)
- `NewCalculatorsDomainTest` (`10/10 PASS`)
- `NpsVatsalyaCalculatorTest` (`19/19 PASS`)
- `PortfolioSnapshotTest` (`5/5 PASS`)
- `RoomHistoryMigrationTest` (`2/2 PASS`)
- `RoomLegacyPlansMigrationTest` (`7/7 PASS`)
- `SecurityHardeningAuditTest` (`4/4 PASS`)
- `StockAverageChargesGoldenTest` (`5/5 PASS`)
- `StockTradingCalculatorsTest` (`15/15 PASS`)
- `UnifiedReminderLogicTest` (`8/8 PASS`)
- `WhatsAppShareHelperTest` (`3/3 PASS`)

### C. SDK-36 Robolectric Compose UI Suites (`BLOCKED`)
Command attempted:
`gradle --no-daemon --no-build-cache :app:testDebugUnitTest --tests "com.example.HomeRedesignNavigationUiTest" --console=plain`

| Suite | Status | Root Cause |
|---|---|---|
| `HomeRedesignNavigationUiTest` (`@Config(sdk = [36])`) | **BLOCKED** | Failed at `classMethod` (`MavenArtifactFetcher.java:129` -> `HttpURLConnection` HTTP 429 from `repo1.maven.org` downloading `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7.jar`). |
| Existing 8 external-QA SDK-36 suites (`IncomeTaxContainmentTest`, `IncomeTaxUiAndPdfTest`, `ProductRestructuringTest`, `PostRestructuringQaVerificationTest`, `NexzyDesignSystemAndRedesignTest`, `PdfGeneratorTest`, `BiometricSecurityTest`, `FirebaseAppCheckSecurityTest`) | **BLOCKED** (not re-executed locally due to same HTTP 429) | Same container Maven Central HTTP 429 block on SDK 36 Robolectric artifact; verified compiling cleanly in `:app:compileDebugUnitTestKotlin`. |

---

## 8. Impact on Pre-Prompt-8D UI Test Suites (Audit Findings)

Per Prompt 8D.1 instructions, **no existing test assertions were weakened or altered**. External QA on GitHub Actions (`ubuntu-latest`) should note the following **intentional UI spec changes** from Prompt 8D that affect pre-8D UI tests:

1. **`ProductRestructuringTest.kt` & `PostRestructuringQaVerificationTest.kt`:**
   - Still assert legacy bottom-nav test tags (`nav_item_tools`, `nav_item_card_match`, `nav_item_my_money`), legacy Featured tile (`home_featured_tile_card_match`), and legacy 5 `ToolsGroupCategory` filter chips (`tools_group_chip_gold_other`, etc.) which Prompt 8D intentionally replaced with `nav_item_calculators`, `nav_item_card_compare`, `nav_item_loan_explainer`, the 6 `ExploreCategory` cards/chips, and `TopNavBar` `MY_MONEY`.
2. **`HomeGroupCardsTest.kt`, `HomeScreenRedesignUiTest.kt`, `HeroCardUiTest.kt`, `NexzyDesignSystemAndRedesignTest.kt`:**
   - Assert legacy Home sections (`home_group_card_featured_tools`, `home_group_card_*`, `quick_access_*`) that Prompt 8D replaced with `HomeExploreCalculatorsSection` (`home_category_card_*`) between the Daily Financial Insight banner and `Saved Goals & Plans`.
   - Note: Underlying domain helpers (`CalculatorType.groupedForTools`, `HomeCalculatorGroups`) were kept intact, so domain assertions in those tests remain valid, while legacy UI tag assertions reflect the pre-8D layout.

---

## 9. Remaining Blockers & Next Action for External QA

1. **Runtime Verification Needed Outside Rate-Limited Container:**
   - Execute `HomeRedesignNavigationUiTest` (plus the 8 QA suites via `.github/workflows/android-external-qa.yml` / `./run_qa_tests.sh`) on an unthrottled GitHub Actions runner or local workstation with Android SDK 36 & Maven Central access:
     ```bash
     ./gradlew :app:testDebugUnitTest --tests "com.example.HomeRedesignNavigationUiTest" --tests "com.example.HomeSixCategoryMappingTest"
     ```
2. **Legacy UI Test Alignment (Separate Follow-Up Approval Required):**
   - If `ProductRestructuringTest`, `PostRestructuringQaVerificationTest`, `HomeGroupCardsTest`, `HomeScreenRedesignUiTest`, `HeroCardUiTest`, and `NexzyDesignSystemAndRedesignTest` are expected to run in CI after Prompt 8D, authorize a follow-up prompt to update their superseded Home/bottom-nav test tags to match the approved Prompt 8D UI spec (or retire/replace the superseded pre-8D layout assertions).
