# Prompt 8G.1 — Gradle Configuration Change Audit

**Audit Scope:** Read-only inspection of Gradle, wrapper, version catalog, and documentation/script changes made prior to external QA execution (`build.gradle.kts`, `settings.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `docs/PROMPT_8G_EXTERNAL_QA_EXECUTION_GUIDE.md`, and `run_qa_tests.sh`).  
**Date:** 2026-11-26  
**Prompt 8G.2 Status:** **RESTORED TO ORIGINAL BASELINE (`RepositoriesMode.FAIL_ON_PROJECT_REPOS` + clean `build.gradle.kts`)**  
**Compilation Verification (`compile_applet`):** **PASS — `Build succeeded - the applet is compiled`**  
**Prompt 8D Status:** **NOT STARTED / NOT AUTHORIZED**

---

## 1. Change History & File Inventory

*(Note: The workspace does not contain a `.git` repository directory; this audit was verified directly against the current files on disk and the recorded session change history.)*

| File | Current Status vs. Pre-8G Baseline | Exact Details |
|---|---|---|
| `build.gradle.kts` (root) | **Modified** (in response to the user request preceding 8G) | Added `buildscript { repositories { google(); mavenCentral() } }` (lines `2–7`) and `allprojects { repositories { google(); mavenCentral() } }` (lines `16–21`). `plugins { ... }` block (lines `9–14`) is unchanged. |
| `settings.gradle.kts` | **Modified** (supporting the `build.gradle.kts` change) | Changed `dependencyResolutionManagement.repositoriesMode` from `RepositoriesMode.FAIL_ON_PROJECT_REPOS` to `RepositoriesMode.PREFER_PROJECT` (line `18`). `pluginManagement` and `dependencyResolutionManagement.repositories` (`google()`, `mavenCentral()`) remain unchanged. |
| `app/build.gradle.kts` | **Unchanged (All Probes Fully Reverted)** | Temporary probes (`robolectricSdkDeps` / `prepareRobolectricSdkDeps` in 8F, and `robolectric.dependency.repo.url` / `robolectric.dependency.repo.id` in the pre-8G turn) were completely reverted. `app/build.gradle.kts` (`292` lines) matches its exact original state (`compileSdk = 36` `minorApiLevel = 1`, `targetSdk = 36`, `minSdk = 24`, signing configs, dependencies, `GenerateOssLicensesTask`, `tasks.withType<Test>().configureEach { maxHeapSize = "2048m" }`). |
| `gradle/libs.versions.toml` | **Unchanged** | All 45 version keys and library/plugin declarations are untouched. |
| `gradle/wrapper/gradle-wrapper.properties` | **Unchanged** | `distributionUrl=https\://services.gradle.org/distributions/gradle-9.3.1-bin.zip` untouched. |
| `gradle.properties` | **Unchanged** | All JVM/cache/Google-services flags untouched. |
| `docs/PROMPT_8G_EXTERNAL_QA_EXECUTION_GUIDE.md` | **Created** (`252` lines) | Documents verified toolchain, prerequisites, dependency pre-seeding, individual/combined commands for the 8 blocked + 4 regression suites, report capture, triage guide, and an uncommitted CI proposal. |
| `run_qa_tests.sh` | **Created** (requested after 8G) | Bash runner iterating all 8 blocked Robolectric suites individually with per-suite logs and XML report preservation. |

---

## 2. Rationale for Each Gradle Configuration Change

1. **Root `build.gradle.kts` (`buildscript` and `allprojects` repositories):**
   - Added explicitly per the user instruction: *"Update the build.gradle.kts to include the Google Maven repository in the buildscript and project repositories block to resolve the Robolectric dependency resolution error (HTTP 429)."*
   - `buildscript { ... }` was placed above `plugins { ... }` as required by Gradle Kotlin DSL syntax, and `allprojects { repositories { google(); mavenCentral() } }` declares the project-level repository block.
2. **`settings.gradle.kts` (`RepositoriesMode.FAIL_ON_PROJECT_REPOS` -> `RepositoriesMode.PREFER_PROJECT`):**
   - Necessary to keep the build valid once `allprojects { repositories { ... } }` was added to `build.gradle.kts`.
   - Under `FAIL_ON_PROJECT_REPOS`, Gradle immediately aborted configuration with:  
     `Build was configured to prefer settings repositories over project repositories but repository 'Google' was added by build file 'build.gradle.kts'`.
   - Switching to `RepositoriesMode.PREFER_PROJECT` allows root `build.gradle.kts` project repositories to evaluate cleanly without error while keeping `google()` and `mavenCentral()` intact.

---

## 3. Compliance Verification Checklist

| Verification Item | Status | Evidence |
|---|---|---|
| No dependency versions changed | **CONFIRMED** | `gradle/libs.versions.toml` is untouched; `app/build.gradle.kts` `dependencies { ... }` (`lines 90–152`) is untouched. |
| No Android SDK versions changed | **CONFIRMED** | `app/build.gradle.kts`: `compileSdk { version = release(36) { minorApiLevel = 1 } }`, `minSdk = 24`, `targetSdk = 36`. |
| No Gradle wrapper, AGP, or Robolectric versions changed | **CONFIRMED** | `gradle-9.3.1-bin.zip` (`gradle/wrapper/gradle-wrapper.properties`), `agp = "9.1.1"`, `kotlin = "2.2.10"`, `robolectric = "4.16.1"` (`gradle/libs.versions.toml`). |
| No untrusted repository introduced | **CONFIRMED** | Only standard `google()` (`dl.google.com`) and `mavenCentral()` (`repo.maven.apache.org`) are configured in `settings.gradle.kts` and `build.gradle.kts`. |
| Existing plugin & dependency resolution remains valid | **CONFIRMED** | `compile_applet` succeeds cleanly (`Build succeeded - the applet is compiled`). |
| Temporary repository probes fully reverted | **CONFIRMED** | Inspected `app/build.gradle.kts` (`lines 150–154` and `285–292`): zero `robolectricSdkDeps`, `prepareRobolectricSdkDeps`, or `robolectric.dependency.repo.*` test properties remain. |
| No application Kotlin code modified | **CONFIRMED** | Zero `.kt` files under `app/src/` were modified. |

---

## 4. Technical Audit Findings & Recommendation (Approval Requested Before Any Edit)

No build-breaking, insecure, or untrusted repository configuration was introduced; **`compile_applet` passes cleanly**. However, this audit flags two architectural/effectiveness observations for your review:

1. **Gradle Best-Practice Coupling (`PREFER_PROJECT` vs. `FAIL_ON_PROJECT_REPOS`):**
   - Modern Gradle 9.x / AGP 9.x projects centralize repositories in `settings.gradle.kts` using `RepositoriesMode.FAIL_ON_PROJECT_REPOS` and avoid `allprojects { repositories { ... } }` in root `build.gradle.kts` (which works against Gradle Project Isolation and triggers legacy `PREFER_PROJECT` mode).
   - Because `settings.gradle.kts` already declared `google()` and `mavenCentral()` in both `pluginManagement` and `dependencyResolutionManagement`, the blocks in `build.gradle.kts` are functionally redundant.
2. **No Effect on Robolectric HTTP 429:**
   - Neither `google()` (`dl.google.com`) nor `build.gradle.kts` repository blocks resolve `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7`: Google Maven does not host `org.robolectric:*` artifacts, and Robolectric's runtime `MavenArtifactFetcher` bypasses Gradle's `repositories {}` to query `repo1.maven.org` directly.

**Recommendation (No Changes Made During Audit):**  
Leave as-is if you explicitly want `buildscript`/`allprojects` preserved in `build.gradle.kts` (verified harmless and compiling), **or approve reverting `build.gradle.kts` and `settings.gradle.kts` back to the clean `RepositoriesMode.FAIL_ON_PROJECT_REPOS` baseline** before running external QA.

---

## 5. Build Verification Result

- **Command / Tool Executed:** `compile_applet`
- **Actual Result:** `Build succeeded - the applet is compiled`
- **Prompt 8D Status:** **NOT STARTED**

---

## 6. Prompt 8G.2 — Approved Restoration, Final Verification & Runner Script Inspection

Following user approval in Prompt 8G.2, the redundant repository configuration changes identified in Section 4 were cleanly reverted.

### A. Restored Files & Final Verified Configuration

| File | Action Taken in 8G.2 | Final Verified State |
|---|---|---|
| `settings.gradle.kts` | Restored line `18` from `RepositoriesMode.PREFER_PROJECT` back to `RepositoriesMode.FAIL_ON_PROJECT_REPOS` | **28 lines / 550 bytes** — `pluginManagement`, `foojay-resolver-convention`, `dependencyResolutionManagement` (`google()`, `mavenCentral()`, `FAIL_ON_PROJECT_REPOS`), `rootProject.name = "NexzyMoney"`, `include(":app")` match the exact original baseline. *(Supersedes the `PREFER_PROJECT` note in `docs/PROMPT_8G_EXTERNAL_QA_EXECUTION_GUIDE.md` line `23`.)* |
| `build.gradle.kts` (root) | Removed the `buildscript { repositories { ... } }` and `allprojects { repositories { ... } }` blocks | **8 lines / 319 bytes** — contains only the original comment and the 4 `plugins { ... apply false }` declarations. |
| `app/build.gradle.kts` | **Not modified** | **292 lines** — verified clean prior to 8G.2; zero Prompt 8F/8G probes remain. |
| `gradle/libs.versions.toml` & `gradle/wrapper/gradle-wrapper.properties` | **Not modified** | AGP `9.1.1`, Kotlin `2.2.10`, Robolectric `4.16.1`, Gradle `9.3.1`, `compileSdk = 36.1`, `targetSdk = 36`, `minSdk = 24` unchanged. |
| `app/src/` (Kotlin & tests) | **Not modified** | Zero application source files or test assertions modified. |

### B. Post-Restoration Build Verification

- **Command / Tool Executed:** `compile_applet` (run after restoring `build.gradle.kts` and `settings.gradle.kts`)
- **Actual Result:** `Build succeeded - the applet is compiled`

### C. `/run_qa_tests.sh` Static Inspection (Not Executed in Throttled Container)

Inspected `/run_qa_tests.sh` (`95 lines`):

| Requirement | Verified Implementation in `/run_qa_tests.sh` | Status |
|---|---|---|
| Runs all 8 blocked Robolectric suites | `SUITES` array (`lines 28–37`) lists all 8 exact class names: `IncomeTaxContainmentTest`, `IncomeTaxUiAndPdfTest`, `ProductRestructuringTest`, `PostRestructuringQaVerificationTest`, `NexzyDesignSystemAndRedesignTest`, `PdfGeneratorTest`, `BiometricSecurityTest`, `FirebaseAppCheckSecurityTest`. | **PASS** |
| Records individual exit codes | Captures Gradle's exact exit code per suite via `exit_code="${PIPESTATUS[0]}"` (`line 62`), prints exit codes for `[FAIL]` suites (`line 77`), and exits `1` if `FAILED > 0` (`lines 90–92`). | **PASS** |
| Preserves individual logs & JUnit XML reports | Pipes each suite's stdout/stderr to `$LOG_DIR/${suite}.log` (`line 61`) and copies `app/build/test-results/testDebugUnitTest/TEST-com.example.${suite}.xml` into `$XML_ARCHIVE_DIR/` immediately after each suite (`lines 64–66`) before the next Gradle run overwrites `test-results/`. | **PASS** |
| Failure in one suite does not stop subsequent suites | Uses `set -uo pipefail` (`line 2`, intentionally omitting `-e`), so the `for suite in "${SUITES[@]}"` loop executes all 8 suites regardless of individual failures. | **PASS** |
| Does not silently treat dependency failures as passes | Only `exit_code -eq 0` increments `PASSED` (`lines 68–70`); non-zero runs matching `MavenArtifactFetcher|HTTP response code: 429|Could not GET|Could not resolve` increment both `FAILED` and `BLOCKED_ENV` and log `[BLOCKED]` (`lines 71–74`). | **PASS** |

