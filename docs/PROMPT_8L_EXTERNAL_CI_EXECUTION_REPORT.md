# Prompt 8L — External CI Execution & Home Redesign Release Verification Report

**Status:** **PENDING OWNER PUSH & GITHUB ACTIONS EXECUTION** (Workspace Prepared & CI Workflow Updated; Live GitHub Actions Run Not Yet Executed)  
**Date:** 2026-11-28  
**CI Run URL:** **NOT EXECUTED YET** *(requires owner push to GitHub and workflow trigger)*  
**Commit SHA:** **NONE** *(workspace contains no `.git/` directory or remote; no repository was initialized or pushed without owner approval)*  

---

## 1. Step 1 — Repository & CI Workflow Preparation

### A. Inspected Files
- `.github/workflows/android-external-qa.yml`
- `gradlew` (`249` lines), `gradlew.bat` (`94` lines), `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties` (`distributionUrl=https\://services.gradle.org/distributions/gradle-9.3.1-bin.zip`)
- `run_qa_tests.sh` (`95` lines)
- `.gitignore`
- `docs/PROMPT_8D_HOME_SCREEN_IMPLEMENTATION_REPORT.md`
- Workspace root (`/`): confirmed **no `.git/` directory** and **no Git remote** exist. Per Prompt 8L instructions, no Git repository was initialized and nothing was committed or pushed.

### B. CI Preparation Updates Made in Prompt 8L
1. **`.github/workflows/android-external-qa.yml` Updated:**
   - Kept `Verify Gradle Wrapper & Compile Kotlin Sources` (`id: compile`), `Run 8 Blocked Robolectric Suites via run_qa_tests.sh` (`id: robolectric_8`), and `Rerun 4 Mandatory Regression Suites` (`id: regression_4`).
   - Added explicit step **`Run Home Redesign Navigation & Category Mapping Tests (Prompt 8D)` (`id: home_redesign_qa`)** executing:
     - `com.example.HomeRedesignNavigationUiTest`
     - `com.example.HomeSixCategoryMappingTest`
   - Configured `home_redesign_qa` with `if: (success() || failure()) && steps.compile.outcome == 'success'`, saving `qa-logs/home-redesign/home-redesign.log`, `qa-logs/home-redesign/exit_code.txt` (`PASS` / `BLOCKED` / `FAIL` + numeric exit code), JUnit XMLs (`qa-logs/home-redesign/xml/TEST-*.xml`), and HTML reports before `regression_4` clears `app/build/test-results/testDebugUnitTest/`.
   - Updated `Publish QA Summary to Job Summary` (`if: always()`) to display `qa-logs/home-redesign/exit_code.txt` alongside `qa-logs/robolectric-8/summary.txt` and `qa-logs/regression-4/exit_code.txt`.
   - Retained `Upload QA Logs, Exit Codes, and JUnit XML Artifacts` (`actions/upload-artifact@v4`, `if: always()`, artifact name `nexzymoney-external-qa-evidence-${{ github.run_number }}`, `retention-days: 30`).
2. **`.gitignore` Updated:**
   - Added `qa-logs/` so historical throttled container logs (`qa-logs/20261126_161857/`) are automatically excluded when the owner commits and pushes the repository.

### C. Required Files to Include in the Owner's GitHub Push
All project source, resource, Gradle, wrapper, workflow, test, and documentation files must be pushed **excluding** `qa-logs/20261126_161857/` (now ignored by `.gitignore`), specifically including:

- **Prompt 8D / 8D.1 Application & Test Implementation:**
  - `app/src/main/java/com/example/model/CalculatorModels.kt`
  - `app/src/main/java/com/example/ui/components/HomeCategoryGrid.kt`
  - `app/src/main/java/com/example/ui/components/GroupCard.kt`
  - `app/src/main/java/com/example/ui/components/TopNavBar.kt`
  - `app/src/main/java/com/example/ui/screens/HomeScreen.kt`
  - `app/src/main/java/com/example/ui/screens/CalculatorsScreen.kt`
  - `app/src/main/java/com/example/MainActivity.kt`
  - `app/src/test/java/com/example/HomeSixCategoryMappingTest.kt`
  - `app/src/test/java/com/example/HomeRedesignNavigationUiTest.kt`
- **CI / Wrapper / Runner / Hygiene Files:**
  - `.github/workflows/android-external-qa.yml`
  - `run_qa_tests.sh`
  - `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`
  - `.gitignore` (excludes `qa-logs/`)
- **Verification Reports:**
  - `docs/PROMPT_8D_HOME_SCREEN_IMPLEMENTATION_REPORT.md`
  - `docs/PROMPT_8L_EXTERNAL_CI_EXECUTION_REPORT.md`
- **Excluded Historical Artifacts:**
  - `qa-logs/20261126_161857/` (excluded via `.gitignore`; do not force-add)

---

## 2. Step 2 & Step 3 — Current Suite Status Matrix (Strict Classification)

> **Rule Enforced:** External GitHub Actions has **not** run yet. Local container results from Prompt 8D.1 are reported strictly alongside CI status; no `BLOCKED` or unexecuted CI suite is marked `PASS`.

### A. Eight Required SDK-36 Robolectric Suites (`run_qa_tests.sh`)

| # | Suite | Local Container Status | External CI Status | Reason / Evidence |
|---:|---|---|---|---|
| 1 | `IncomeTaxContainmentTest` | **BLOCKED** | **BLOCKED (Not Run Yet)** | Maven Central HTTP 429 on `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7.jar` in container; awaiting owner push & GitHub Actions run |
| 2 | `IncomeTaxUiAndPdfTest` | **BLOCKED** | **BLOCKED (Not Run Yet)** | Same SDK-36 Maven 429 block; awaiting GitHub Actions run |
| 3 | `ProductRestructuringTest` | **BLOCKED** | **BLOCKED (Not Run Yet)** | Same SDK-36 Maven 429 block; awaiting GitHub Actions run *(Note: contains legacy pre-8D nav/tool test tags noted in Prompt 8D.1 report)* |
| 4 | `PostRestructuringQaVerificationTest` | **BLOCKED** | **BLOCKED (Not Run Yet)** | Same SDK-36 Maven 429 block; awaiting GitHub Actions run *(Note: contains legacy pre-8D nav/tool test tags noted in Prompt 8D.1 report)* |
| 5 | `NexzyDesignSystemAndRedesignTest` | **BLOCKED** | **BLOCKED (Not Run Yet)** | Same SDK-36 Maven 429 block; awaiting GitHub Actions run *(Note: contains legacy `home_featured_tile_*` tag assertions noted in Prompt 8D.1 report)* |
| 6 | `PdfGeneratorTest` | **BLOCKED** | **BLOCKED (Not Run Yet)** | Same SDK-36 Maven 429 block; awaiting GitHub Actions run |
| 7 | `BiometricSecurityTest` | **BLOCKED** | **BLOCKED (Not Run Yet)** | Same SDK-36 Maven 429 block; awaiting GitHub Actions run |
| 8 | `FirebaseAppCheckSecurityTest` | **BLOCKED** | **BLOCKED (Not Run Yet)** | Same SDK-36 Maven 429 block; awaiting GitHub Actions run |

### B. Prompt 8D Home Redesign Suites (`home_redesign_qa` step)

| Suite | Local Container Status | External CI Status | Notes |
|---|---|---|---|
| `HomeRedesignNavigationUiTest` (`@Config(sdk = [36])`) | **BLOCKED** (`MavenArtifactFetcher` HTTP 429) | **BLOCKED (Not Run Yet)** | Compiled cleanly; explicitly added to `.github/workflows/android-external-qa.yml` (`home_redesign_qa`) for runtime CI execution |
| `HomeSixCategoryMappingTest` (Pure JVM) | **PASS** (`3/3`) | **NOT YET RUN IN CI** | Verified in Prompt 8D.1; also included in `home_redesign_qa` |

### C. Four Mandatory Regression Suites (`regression_4` step)

| Suite | Local Container Status (Prompt 8D.1) | External CI Status |
|---|---|---|
| `IncomeTaxEngineTest` | **PASS** (`11/11`) | **NOT YET RUN IN CI** |
| `FinalRegressionTest` | **PASS** (`7/7`) | **NOT YET RUN IN CI** |
| `WhatsAppShareHelperTest` (`@Config(sdk = [34])`) | **PASS** (`3/3`) | **NOT YET RUN IN CI** |
| `FinancialCalculatorsTest` | **PASS** (`11/11`) | **NOT YET RUN IN CI** |

*(Total across all 27 pure-JVM and cached SDK-34 suites in local container: **243/243 PASS**; see `docs/PROMPT_8D_HOME_SCREEN_IMPLEMENTATION_REPORT.md`.)*

---

## 3. Step 4 — Expected CI Evidence & Remaining Blockers

### Collected CI Evidence Fields (Current)
- **GitHub Actions Run URL:** *Pending owner push & workflow execution*
- **Commit SHA:** *Pending owner commit & push*
- **Individual Suite Logs (Produced by CI):**
  - `qa-logs/robolectric-8/<Suite>.log` + `qa-logs/robolectric-8/summary.txt`
  - `qa-logs/home-redesign/home-redesign.log` + `qa-logs/home-redesign/exit_code.txt`
  - `qa-logs/regression-4/regression.log` + `qa-logs/regression-4/exit_code.txt`
- **JUnit XML Reports (Produced by CI):**
  - `qa-logs/robolectric-8/xml/TEST-com.example.<Suite>.xml`
  - `qa-logs/home-redesign/xml/TEST-com.example.HomeRedesignNavigationUiTest.xml`
  - `qa-logs/home-redesign/xml/TEST-com.example.HomeSixCategoryMappingTest.xml`
  - `qa-logs/regression-4/xml/TEST-com.example.*.xml`
- **Downloadable CI Artifact:** `nexzymoney-external-qa-evidence-<run_number>` (`retention-days: 30`)

### Remaining Blockers & Exact Owner Action Required
1. **Owner GitHub Push Required:** Export/push the project (ensuring `qa-logs/20261126_161857/` is excluded via `.gitignore`) to your GitHub repository (`main` or `master` branch) and trigger **Android External Robolectric QA** (`.github/workflows/android-external-qa.yml`) via push or `workflow_dispatch`.
2. **Post-Run Inspection Required:** Once the GitHub Actions run completes, share the **workflow run URL**, **commit SHA**, and/or downloaded **`nexzymoney-external-qa-evidence-<run_number>`** logs/XMLs so Prompt 8L Steps 2–4 can be completed with verified CI evidence.
3. **Known Legacy UI Test Divergence Risk:** As flagged in `docs/PROMPT_8D_HOME_SCREEN_IMPLEMENTATION_REPORT.md` §8, `ProductRestructuringTest`, `PostRestructuringQaVerificationTest`, and `NexzyDesignSystemAndRedesignTest` still contain pre-8D UI assertions (`nav_item_tools`, `nav_item_my_money`, `home_featured_tile_*`, 5 `ToolsGroupCategory` chips) that were preserved untouched per Prompt 8D.1 rules and may report `FAIL` in CI until a follow-up prompt updates those legacy assertions to match the approved Prompt 8D UI spec.
