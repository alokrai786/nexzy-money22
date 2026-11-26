# Prompt 8J — GitHub CI Feasibility Assessment (READ-ONLY)

**Assessment Mode:** Read-Only Architecture & CI/CD Feasibility Review  
**Date:** 2026-11-26  
**Verdict:** **FEASIBLE (YES, with 2 repository prerequisites before first CI run)** — GitHub Actions (`ubuntu-latest`) can execute `/run_qa_tests.sh` (all 8 SDK-36 Robolectric suites) and the 4 regression suites without modifying application code, Gradle dependencies, SDK targets, or test assertions.  
**GitHub Actions Execution Status:** **NOT EXECUTED** (no `.git` or `.github/workflows/` exists in the local workspace yet).  
**Prompt 8D Authorization:** **NO — NOT AUTHORIZED**

---

## 1. Current Repository Readiness & Inspection Findings

| Area | Current Workspace State | CI Readiness |
|---|---|---|
| **Git / GitHub Metadata** | Workspace root (`/`) has **no `.git/` directory** and **no `.github/` directory**. | **Action Needed:** Push/export project to a GitHub repository branch and add a workflow YAML (only after separate approval). |
| **Gradle Wrapper** | `gradle/wrapper/gradle-wrapper.properties` targets `gradle-9.3.1-bin.zip`, but **`./gradlew` and `gradle/wrapper/gradle-wrapper.jar` are absent**. | **Handled by CI Setup:** Either use `gradle/actions/setup-gradle@v4` (`gradle-version: 9.3.1`) or generate/commit the wrapper (`gradle wrapper --gradle-version 9.3.1`). |
| **Gradle / AGP / Kotlin** | Gradle `9.3.1`, AGP `9.1.1`, Kotlin `2.2.10`, KSP `2.3.5`, Google Services `4.5.0`, `RepositoriesMode.FAIL_ON_PROJECT_REPOS`. | **Ready:** Clean baseline restored in Prompt 8G.2; `compile_applet` passes. |
| **JDK Requirement** | **JDK 21** (`compileOptions` `VERSION_11`; AGP `9.1.1` + Gradle `9.3.1` verified on Temurin `21.0.13+9-LTS`). | **Ready:** Standard on `actions/setup-java@v4` (`temurin`, `21`). |
| **Android SDK Requirement** | `compileSdk = 36` (`minorApiLevel = 1`), `targetSdk = 36`, `minSdk = 24`. | **Setup Required in Job:** `ubuntu-latest` runners require explicit SDK `platforms;android-36.1` (and license acceptance) via `sdkmanager`. |
| **Robolectric Requirement** | `robolectric = "4.16.1"`, `isIncludeAndroidResources = true`, `maxHeapSize = "2048m"`; requires `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7` (plus SDK 34 artifact for `WhatsAppShareHelperTest`). | **Ready with Caching:** CI should cache `~/.m2/repository/org/robolectric` and `~/.gradle/caches`. |
| **Secrets & Keystores** | `.env.example` requires **zero client-side `GEMINI_API_KEY`**; `app/google-services.json` is tracked; `googleServices.missing.passthrough=true` is set. `debug.keystore` is gitignored (`debug.keystore.base64` exists if APKs are built later, not needed for `:app:testDebugUnitTest`). | **Ready:** Unit tests require **zero GitHub Secrets**. |
| **`/run_qa_tests.sh`** | 95-line `bash` script (`set -uo pipefail`), auto-falls back from `./gradlew` to `gradle`, runs all 8 suites sequentially without aborting on failure, captures `PIPESTATUS[0]`, saves per-suite logs, archives XMLs, and tags HTTP 429/network errors as `[BLOCKED]`. | **Compatible with `ubuntu-latest`** (invoke via `bash ./run_qa_tests.sh` so checkout file permissions cannot block execution). |

---

## 2. Exact Missing Prerequisites (Before GitHub Actions Can Run)

1. **GitHub Repository & Branch:** The workspace must be pushed to a GitHub repository (e.g., `main` or a dedicated QA branch).
2. **Approved Workflow File:** No `.github/workflows/*.yml` exists yet (intentionally not created under Prompt 8J read-only rules).
3. **Gradle Binary / Wrapper on Runner:** Because `./gradlew` and `gradle-wrapper.jar` are not present in `/`, the CI job must provision Gradle `9.3.1` via `gradle/actions/setup-gradle@v4` (recommended, zero repo changes) unless wrapper files are committed separately.
4. **Android SDK `36.1` Installation on Runner:** Must accept SDK licenses and install `platforms;android-36.1` (or `platforms;android-36`) + `build-tools;36.0.0` during job setup.

---

## 3. Recommended CI Runner Configuration

- **Runner Image:** `ubuntu-latest` (x86_64 Linux, standard GitHub-hosted runner: 4 vCPU, 16 GB RAM, ~14+ GB free SSD — comfortably satisfies `org.gradle.jvmargs=-Xmx4g` and `maxHeapSize = "2048m"`).
- **Java Toolchain:** `actions/setup-java@v4` with `distribution: 'temurin'`, `java-version: '21'`.
- **Gradle Provisioning:** `gradle/actions/setup-gradle@v4` with `gradle-version: '9.3.1'` (automatically handles Gradle cache + puts `gradle` 9.3.1 on `PATH` for `run_qa_tests.sh`).
- **Android SDK Provisioning:** `android-actions/setup-android@v3`, followed by license acceptance and installing `platforms;android-36.1`, `build-tools;36.0.0`, `platform-tools`.
- **Robolectric Artifact Caching:** `actions/cache@v4` caching `~/.m2/repository/org/robolectric` keyed by `robolectric-4.16.1-sdk36-${{ runner.os }}` so Maven Central is queried only on cache miss.

---

## 4. Proposed Workflow Stages & Commands (Not Committed)

*(Proposed workflow structure only — no YAML file created in this read-only assessment.)*

1. **Stage 1 — Checkout & Toolchain Setup**
   - `actions/checkout@v4`
   - `actions/setup-java@v4` (`temurin`, `21`)
   - `android-actions/setup-android@v3`
   - Install Android SDK components:
     ```bash
     yes | sdkmanager --licenses >/dev/null || true
     sdkmanager "platforms;android-36.1" "build-tools;36.0.0" "platform-tools"
     ```
   - `gradle/actions/setup-gradle@v4` (`gradle-version: 9.3.1`)
   - `actions/cache@v4` for `~/.m2/repository/org/robolectric`
2. **Stage 2 — Compile Verification**
   ```bash
   gradle :app:compileDebugKotlin :app:compileDebugUnitTestKotlin --console=plain
   ```
3. **Stage 3 — Execute All 8 Robolectric Suites (`run_qa_tests.sh`)**
   ```bash
   QA_LOG_DIR="qa-logs/robolectric-8" bash ./run_qa_tests.sh
   ```
   - Runs `IncomeTaxContainmentTest`, `IncomeTaxUiAndPdfTest`, `ProductRestructuringTest`, `PostRestructuringQaVerificationTest`, `NexzyDesignSystemAndRedesignTest`, `PdfGeneratorTest`, `BiometricSecurityTest`, and `FirebaseAppCheckSecurityTest` sequentially.
   - Records exit code `0` (all pass) or `1` (any failure or `BLOCKED`), while preserving all 8 individual `.log` files, `summary.txt`, and `xml/TEST-*.xml`.
4. **Stage 4 — Execute All 4 Regression Suites (`if: always()` after Stage 2 passes)**
   ```bash
   mkdir -p qa-logs/regression-4/xml qa-logs/regression-4/html
   gradle :app:testDebugUnitTest --rerun \
     --tests "com.example.IncomeTaxEngineTest" \
     --tests "com.example.FinalRegressionTest" \
     --tests "com.example.WhatsAppShareHelperTest" \
     --tests "com.example.FinancialCalculatorsTest" \
     --console=plain 2>&1 | tee qa-logs/regression-4/regression.log
   REGRESSION_EXIT="${PIPESTATUS[0]}"
   cp app/build/test-results/testDebugUnitTest/TEST-*.xml qa-logs/regression-4/xml/ || true
   cp -r app/build/reports/tests/testDebugUnitTest/* qa-logs/regression-4/html/ || true
   exit "$REGRESSION_EXIT"
   ```
5. **Stage 5 — Summary & Artifact Upload (`if: always()`)**
   - Append `qa-logs/robolectric-8/summary.txt` and `regression.log` status to `$GITHUB_STEP_SUMMARY`.
   - Upload `qa-logs/` as a downloadable CI artifact (`retention-days: 30`).

---

## 5. Artifact Retention & Reporting Approach

- **Per-Suite Logs & Summary:** `qa-logs/robolectric-8/<SuiteName>.log` (8 files) and `qa-logs/robolectric-8/summary.txt` preserve exact console output and `[PASS]` / `[FAIL]` / `[BLOCKED]` classifications.
- **Per-Suite JUnit XML:** `qa-logs/robolectric-8/xml/TEST-com.example.<SuiteName>.xml` (8 files) + `qa-logs/regression-4/xml/TEST-*.xml` (4 files) avoid Gradle's single-directory overwrite behavior across sequential test runs.
- **Downloadable CI Bundle:** Using `actions/upload-artifact@v4` with `if: always()` guarantees all logs, exit-code summaries, XMLs, and HTML reports remain downloadable even if Stage 3 fails or is blocked.

---

## 6. Risks, Limitations & Realistic Completion Verdict

| Risk / Limitation | Impact | Mitigation (Without Changing Project Config) |
|---|---|---|
| **Maven Central HTTP 429 on Shared GitHub Runner IPs** | GitHub-hosted `ubuntu-latest` runners run on Azure egress pools rather than this throttled container IP, so downloads usually succeed; however, Maven Central occasionally rate-limits Azure CI pools during peak hours. | Cache `~/.m2/repository/org/robolectric` via `actions/cache@v4` (downloads once across runs), or run via a developer workstation / self-hosted GitHub runner if `ubuntu-latest` encounters 429. |
| **Missing `gradlew` Binary in Repo** | Workflows calling `./gradlew` directly will fail unless `setup-gradle` or wrapper generation runs first. | Use `gradle/actions/setup-gradle@v4` (`gradle-version: 9.3.1`), which `run_qa_tests.sh` already detects automatically via `command -v gradle`. |
| **Checkout File Mode (`+x`)** | `git` export/checkout may omit execute bit on `run_qa_tests.sh`. | Invoke `bash ./run_qa_tests.sh` rather than `./run_qa_tests.sh`. |
| **JDK / SDK Package Naming (`36.1` vs `36`)** | `compileSdk` uses `release(36) { minorApiLevel = 1 }`. | Install `"platforms;android-36.1"` (or verify `platforms;android-36` + auto-download with accepted `sdkmanager --licenses`). |

### Final Feasibility Conclusion

**Yes — external QA can realistically be completed through GitHub Actions** once the codebase is pushed to GitHub and an approved workflow YAML is added, **provided** the runner's Azure egress IP is not rate-limited by `repo1.maven.org` during the initial cache-miss download of `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7.jar`. If a GitHub-hosted runner also encounters transient 429 throttling, running the exact same `/run_qa_tests.sh` procedure on a developer workstation or self-hosted runner remains the reliable fallback.

**Prompt 8D remains UNAUTHORIZED** until all 8 Robolectric suites and 4 regression suites actually execute and pass externally.
