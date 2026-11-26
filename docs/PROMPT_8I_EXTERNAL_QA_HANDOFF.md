# Prompt 8I — External QA Handoff & Release-Gate Preservation

**Current Verified Baseline:**
- **4 Regression Suites (Executed Fresh in Prompt 8H):** **32/32 PASS** (`IncomeTaxEngineTest` 11/11, `FinalRegressionTest` 7/7, `WhatsAppShareHelperTest` 3/3, `FinancialCalculatorsTest` 11/11).
- **8 SDK-36 Robolectric Suites (Executed in Container in Prompt 8H):** **0 PASS / 0 Code-Fail / 8 BLOCKED** at sandbox initialization because the container IP receives Maven Central **HTTP 429** for `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7.jar` (evidence in `docs/PROMPT_8H_EXTERNAL_ROBOLECTRIC_QA_REPORT.md` and `qa-logs/20261126_161857/`).
- **Gradle & Code Integrity:** Restored original `RepositoriesMode.FAIL_ON_PROJECT_REPOS` (`settings.gradle.kts`), clean root `build.gradle.kts`, clean `app/build.gradle.kts`, and `compile_applet` verified passing (`docs/PROMPT_8G1_GRADLE_CONFIGURATION_AUDIT.md`).
- **Prompt 8D Gate Status:** **UNAUTHORIZED / PAUSED** until all 8 Robolectric suites and 4 regression suites pass externally with preserved evidence.

---

## 1. Required Environment & Prerequisites

Execute on an **unthrottled independent workstation or CI runner** (outside the rate-limited cloud container):

| Prerequisite | Required Value / Spec | Verification Notes |
|---|---|---|
| **JDK** | **JDK 21** (`Eclipse Temurin 21` recommended) | `JAVA_HOME` set; AGP `9.1.1` + Kotlin `2.2.10` (`compileOptions` source/target `VERSION_11`). |
| **Android SDK** | `platforms;android-36.1` (or `android-36`), `build-tools;36.0.0`, `platform-tools` | Matches `app/build.gradle.kts`: `compileSdk = 36` (`minorApiLevel = 1`), `targetSdk = 36`, `minSdk = 24`. Set `ANDROID_HOME` / `ANDROID_SDK_ROOT`. |
| **Gradle** | **Gradle `9.3.1`** (`gradle/wrapper/gradle-wrapper.properties`) | `gradlew` / `gradle-wrapper.jar` are not committed in the workspace; install Gradle `9.3.1` in `PATH` (or run `gradle wrapper --gradle-version 9.3.1` locally without committing wrapper changes). |
| **Robolectric** | **`4.16.1`** (`gradle/libs.versions.toml`) | Requires `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7` (SDK 36) and SDK 34 artifact (`WhatsAppShareHelperTest`). |
| **System Resources** | >= **8 GB RAM**, >= **2 GB free disk** | `gradle.properties` uses `-Xmx4g`; `Test` worker uses `maxHeapSize = "2048m"`. |
| **Network** | Unthrottled HTTPS to `repo1.maven.org`, `repo.maven.apache.org`, `dl.google.com`, `services.gradle.org` | Avoid shared/rate-limited proxy egress IPs when fetching the >200 MB Robolectric Android 16 jar. |
| **Secrets / Keystores** | None required for unit tests | `app/google-services.json` is already present and `googleServices.missing.passthrough=true` is set. |

---

## 2. Commands to Verify the Environment

Run from the project root (`/app/applet` or exported project directory) before executing any tests:

```bash
# 1. Verify JDK 21 and Gradle 9.3.1
java -version
gradle --version

# 2. Verify Android SDK 36.1 and build-tools are installed
echo "ANDROID_SDK_ROOT=${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
ls -1 "${ANDROID_SDK_ROOT:-$ANDROID_HOME}/platforms"
ls -1 "${ANDROID_SDK_ROOT:-$ANDROID_HOME}/build-tools"

# 3. Verify clean main + unit test compilation without running tests
gradle :app:compileDebugKotlin :app:compileDebugUnitTestKotlin --console=plain
```

Expected compilation outcome: `BUILD SUCCESSFUL` with zero errors.

---

## 3. Exact Command to Execute All 8 Robolectric Suites

Use the verified `/run_qa_tests.sh` runner (which executes each of the 8 suites individually without stopping on failure, records per-suite exit codes, saves individual logs, and archives each JUnit XML before the next Gradle run overwrites `app/build/test-results/testDebugUnitTest/`):

```bash
chmod +x ./run_qa_tests.sh
bash ./run_qa_tests.sh
```

*(Optional deterministic log path: `QA_LOG_DIR=qa-logs/external_$(date +%Y%m%d_%H%M%S) bash ./run_qa_tests.sh`.)*

The script executes these 8 suites in order:
1. `com.example.IncomeTaxContainmentTest`
2. `com.example.IncomeTaxUiAndPdfTest`
3. `com.example.ProductRestructuringTest`
4. `com.example.PostRestructuringQaVerificationTest`
5. `com.example.NexzyDesignSystemAndRedesignTest`
6. `com.example.PdfGeneratorTest`
7. `com.example.BiometricSecurityTest`
8. `com.example.FirebaseAppCheckSecurityTest`

### Optional Single-Run Consolidated HTML Report Command
After `./run_qa_tests.sh` succeeds (`0` blocked/failed), you can also generate one consolidated HTML test report across all 8 suites in a single Gradle invocation:

```bash
gradle :app:testDebugUnitTest --rerun \
  --tests "com.example.IncomeTaxContainmentTest" \
  --tests "com.example.IncomeTaxUiAndPdfTest" \
  --tests "com.example.ProductRestructuringTest" \
  --tests "com.example.PostRestructuringQaVerificationTest" \
  --tests "com.example.NexzyDesignSystemAndRedesignTest" \
  --tests "com.example.PdfGeneratorTest" \
  --tests "com.example.BiometricSecurityTest" \
  --tests "com.example.FirebaseAppCheckSecurityTest" \
  --console=plain
```

---

## 4. Exact Commands to Rerun the 4 Regression Suites

Run all 4 regression suites together after the 8 Robolectric suites complete:

```bash
gradle :app:testDebugUnitTest --rerun \
  --tests "com.example.IncomeTaxEngineTest" \
  --tests "com.example.FinalRegressionTest" \
  --tests "com.example.WhatsAppShareHelperTest" \
  --tests "com.example.FinancialCalculatorsTest" \
  --console=plain
```

Or run individually if isolating a specific regression failure:

```bash
gradle :app:testDebugUnitTest --rerun --tests "com.example.IncomeTaxEngineTest" --console=plain
gradle :app:testDebugUnitTest --rerun --tests "com.example.FinalRegressionTest" --console=plain
gradle :app:testDebugUnitTest --rerun --tests "com.example.WhatsAppShareHelperTest" --console=plain
gradle :app:testDebugUnitTest --rerun --tests "com.example.FinancialCalculatorsTest" --console=plain
```

---

## 5. Collecting Logs, Exit Codes, and JUnit XML Evidence

1. **From `./run_qa_tests.sh` (8 Robolectric suites):**
   - Summary with per-suite status & counts: `qa-logs/<timestamp>/summary.txt`
   - Individual Gradle console logs: `qa-logs/<timestamp>/<SuiteName>.log`
   - Preserved per-suite JUnit XMLs: `qa-logs/<timestamp>/xml/TEST-com.example.<SuiteName>.xml`
   - Runner script exit code: `0` only if all 8 suites pass; `1` if any suite fails or is blocked; `2` if `gradle`/`./gradlew` is missing.
2. **From the 4-suite regression `--rerun`:**
   Preserve regression XMLs, HTML report, and console log into a separate directory so nothing is overwritten:
   ```bash
   mkdir -p qa-logs/external_regression/xml qa-logs/external_regression/html
   gradle :app:testDebugUnitTest --rerun \
     --tests "com.example.IncomeTaxEngineTest" \
     --tests "com.example.FinalRegressionTest" \
     --tests "com.example.WhatsAppShareHelperTest" \
     --tests "com.example.FinancialCalculatorsTest" \
     --console=plain 2>&1 | tee qa-logs/external_regression/regression.log
   echo "REGRESSION_EXIT_CODE=${PIPESTATUS[0]}" | tee -a qa-logs/external_regression/regression.log
   cp app/build/test-results/testDebugUnitTest/TEST-*.xml qa-logs/external_regression/xml/
   cp -r app/build/reports/tests/testDebugUnitTest/* qa-logs/external_regression/html/
   ```

---

## 6. Result Classification Rules (`PASS` / `FAIL` / `BLOCKED`)

Never mark a `BLOCKED` suite as `PASS`:

| Classification | Exact Criteria |
|---|---|
| **PASS** | Gradle exit code is `0`, `TEST-com.example.<Suite>.xml` exists, `tests > 0`, `failures="0"`, `errors="0"`, and `skipped="0"`. |
| **BLOCKED** | Non-zero exit code **and** failure occurs before test methods execute (`classMethod` failure in XML / log containing `MavenArtifactFetcher`, `HTTP response code: 429`, `403`, `503`, `UnknownHostException`, `SocketTimeoutException`, or `Could not resolve`). |
| **FAIL** | Robolectric sandbox initializes cleanly, individual `@Test` methods run, and one or more `<testcase>` entries report `<failure>` or `<error>` (or compilation fails inside project `.kt` files). **Do not edit source/test code automatically during QA capture — record the exact failing test name, assertion message, and stack trace.** |

---

## 7. Sharing Evidence with the Project Owner

Bundle all collected artifacts into a single archive for review and release-gate sign-off:

```bash
tar -czf nexzymoney_external_qa_evidence_$(date +%Y%m%d_%H%M%S).tar.gz \
  qa-logs/ \
  docs/PROMPT_8H_EXTERNAL_ROBOLECTRIC_QA_REPORT.md \
  docs/PROMPT_8I_EXTERNAL_QA_HANDOFF.md
```

Include in the handoff message to the project owner:
1. `summary.txt` contents showing `Passed: 8`, `Failed: 0 (Env/Dependency Blocked: 0)` (or exact failures/blocks if any).
2. Regression summary confirming `32/32` tests passed across `IncomeTaxEngineTest`, `FinalRegressionTest`, `WhatsAppShareHelperTest`, and `FinancialCalculatorsTest`.
3. OS, JDK (`java -version`), Gradle (`gradle --version`), and Android SDK versions used.
4. The `.tar.gz` archive (or CI job link + uploaded `robolectric-qa-reports` artifact).

---

## 8. Troubleshooting Maven Central HTTP 429 (Without Changing Dependencies/Repos)

If the external runner encounters `HTTP response code: 429` from `repo1.maven.org` while fetching `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7`:

1. **Check for partial/corrupt downloads or stale `.lock` files** under `~/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7/` and remove incomplete `.tmp` / `.part` files before retrying.
2. **Pre-seed `~/.m2/repository` once with Maven CLI** (uses standard Maven Central without editing `build.gradle.kts`, `settings.gradle.kts`, or `app/build.gradle.kts`):
   ```bash
   mvn dependency:get \
     -Dartifact=org.robolectric:android-all-instrumented:16-robolectric-13921718-i7:jar \
     -DremoteRepositories=central::default::https://repo1.maven.org/maven2
   ```
   Once `android-all-instrumented-16-robolectric-13921718-i7.jar` exists in `~/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7/`, Robolectric `4.16.1` resolves it locally without re-downloading.
3. **Avoid shared/rate-limited NAT or VPN IPs:** Run from a dedicated residential/corporate developer IP or a clean CI runner (e.g., GitHub Actions `ubuntu-latest` with `~/.m2/repository/org/robolectric` cached across runs).
4. **Do NOT** downgrade `robolectric` (`4.16.1`), change `@Config(sdk = [36])` / `targetSdk = 36`, add untrusted Maven repositories, or substitute an SDK-34 jar for SDK 36.
