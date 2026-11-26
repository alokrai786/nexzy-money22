# Prompt 8G — External Robolectric QA Execution Guide

**Purpose:** Reproducible external QA execution procedure for running the 8 SDK-36 Robolectric test suites (and 4 baseline regression suites) on an unthrottled developer workstation or CI runner without modifying production code, SDK targets, Gradle/AGP versions, or Robolectric versions.  
**Date:** 2026-11-26  
**Status of Blocked Suites:** **NOT EXECUTED** (blocked in container by Maven Central HTTP 429; must be executed externally before authorizing Prompt 8D).

---

## 1. Verified Project Build & Test Configuration

| Component | Exact Configured Value | Source File |
|---|---|---|
| **Gradle Version** | `9.3.1` (`gradle-9.3.1-bin.zip`) | `gradle/wrapper/gradle-wrapper.properties` |
| **Wrapper Note** | Only `gradle/wrapper/gradle-wrapper.properties` is present in the workspace (no `gradlew` / `gradle-wrapper.jar` committed) | `gradle/wrapper/` |
| **Android Gradle Plugin (AGP)** | `9.1.1` | `gradle/libs.versions.toml` |
| **Kotlin / Compose Plugin** | `2.2.10` | `gradle/libs.versions.toml` |
| **KSP / Google Services** | `2.3.5` / `4.5.0` (`missingGoogleServicesStrategy = WARN`) | `gradle/libs.versions.toml`, `app/build.gradle.kts` |
| **JDK Requirement** | **JDK 21** (verified container runtime: Eclipse Adoptium `21.0.13+9-LTS`; Java `compileOptions` target `VERSION_11`) | `gradle --version`, `app/build.gradle.kts` |
| **Android SDK (`compileSdk` / `targetSdk` / `minSdk`)** | `compileSdk = 36` (`minorApiLevel = 1`, i.e., Android 16 / Baklava `36.1`), `targetSdk = 36`, `minSdk = 24` | `app/build.gradle.kts` |
| **Robolectric Version** | `4.16.1` (`isIncludeAndroidResources = true`, `maxHeapSize = "2048m"`) | `gradle/libs.versions.toml`, `app/build.gradle.kts` |
| **Required Robolectric Sandbox Artifact** | `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7` (plus cached SDK 34 artifact for `@Config(sdk = [34])` suites) | Maven Central (`repo1.maven.org`) |
| **Gradle Memory / Cache Flags** | `-Xmx4g`, `org.gradle.configuration-cache=true`, `org.gradle.caching=true`, `org.gradle.parallel=true`, `org.gradle.workers.max=4` | `gradle.properties` |
| **Repositories** | `google()`, `mavenCentral()` (`RepositoriesMode.PREFER_PROJECT`) | `build.gradle.kts`, `settings.gradle.kts` |

---

## 2. Recommended Execution Environment & Prerequisites

1. **Operating System:** Linux (`x86_64`), macOS, or Windows with unthrottled outbound HTTPS access to `dl.google.com`, `repo.maven.apache.org`, `repo1.maven.org`, and `services.gradle.org`.
2. **Java:** **JDK 21** (`JAVA_HOME` pointing to JDK 21, e.g., Eclipse Temurin 21).
3. **Android SDK:** Android SDK installed with `ANDROID_HOME` / `ANDROID_SDK_ROOT` set and packages installed:
   - `platforms;android-36.1` (or `platforms;android-36` matching `compileSdk = 36`, `minorApiLevel = 1`)
   - `build-tools;36.0.0` (or `36.1.0`)
   - `platform-tools`
4. **Gradle CLI:**
   - Install **Gradle 9.3.1** on `PATH` (recommended, matching the environment without modifying repo wrapper files), **or** bootstrap the Gradle wrapper locally once before running tests (`gradle wrapper --gradle-version 9.3.1` and then substitute `./gradlew` for `gradle` in the commands below).
5. **Disk & RAM:** Minimum **8 GB RAM** (`-Xmx4g` Gradle daemon + `2048m` test worker JVM) and at least **2 GB free disk space** (the `android-all-instrumented-16-robolectric-13921718-i7.jar` artifact alone is >200 MB).
6. **Project Secrets / Keystore Notes:**
   - **Unit tests (`:app:testDebugUnitTest`) do NOT require release signing keys or live Firebase credentials.**
   - `app/google-services.json` is already present in `app/`, and `gradle.properties` includes `googleServices.missing.passthrough=true`.

---

## 3. Dependency Resolution Commands (Run First)

Verify project compilation and resolve all Gradle build/test dependencies before executing Robolectric tests:

```bash
# 1. Verify toolchain & project configuration
java -version
gradle --version

# 2. Resolve Gradle dependencies and compile main + unit test Kotlin sources
gradle :app:compileDebugKotlin :app:compileDebugUnitTestKotlin --console=plain
```

### Pre-seeding the Robolectric Android 16 Sandbox Jar (Recommended on CI / Optional Locally)

Robolectric `4.16.1` fetches `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7` at test runtime from Maven Central and caches it under `~/.m2/repository`. To separate artifact download from test execution (e.g., in CI caching or slow networks), pre-fetch it into `~/.m2/repository` using Maven CLI (if installed) **without editing `app/build.gradle.kts`**:

```bash
mvn dependency:get \
  -Dartifact=org.robolectric:android-all-instrumented:16-robolectric-13921718-i7:jar \
  -DremoteRepositories=central::default::https://repo1.maven.org/maven2
```

*Robolectric checks `~/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7/android-all-instrumented-16-robolectric-13921718-i7.jar` automatically before making an HTTP request.*

---

## 4. Exact Test Execution Commands

### A. Individual Commands for the 8 Blocked Suites

> **Important:** Each `gradle :app:testDebugUnitTest` run replaces `app/build/test-results/testDebugUnitTest/` with only the current run's XML files. When running suites one by one, copy or archive `app/build/test-results/testDebugUnitTest/TEST-*.xml` after each suite if you need all 8 individual XML artifacts preserved.

1. **IncomeTaxContainmentTest** (`@Config(sdk = [36])`)
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.IncomeTaxContainmentTest" --console=plain
   ```
2. **IncomeTaxUiAndPdfTest** (`@Config(sdk = [36], shadows = [ShadowPdfDocument])`)
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.IncomeTaxUiAndPdfTest" --console=plain
   ```
3. **ProductRestructuringTest** (`@Config(sdk = [36])`)
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.ProductRestructuringTest" --console=plain
   ```
4. **PostRestructuringQaVerificationTest** (`@Config(sdk = [36])`)
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.PostRestructuringQaVerificationTest" --console=plain
   ```
5. **NexzyDesignSystemAndRedesignTest** (`@Config(sdk = [36])`)
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.NexzyDesignSystemAndRedesignTest" --console=plain
   ```
6. **PdfGeneratorTest** (`@Config(sdk = [36], shadows = [ShadowPdfDocument])`)
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.PdfGeneratorTest" --console=plain
   ```
7. **BiometricSecurityTest** (`@Config(manifest = Config.NONE)` -> defaults to `targetSdk = 36`)
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.BiometricSecurityTest" --console=plain
   ```
8. **FirebaseAppCheckSecurityTest** (`@Config(manifest = Config.NONE)` -> defaults to `targetSdk = 36`)
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.FirebaseAppCheckSecurityTest" --console=plain
   ```

### B. Single Command to Execute All 8 Blocked Suites Together

```bash
gradle :app:testDebugUnitTest \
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

### C. Commands to Execute the 4 Already-Passing Regression Suites

Run all 4 regression suites together (verified 32/32 passing in Prompt 8F):

```bash
gradle :app:testDebugUnitTest \
  --tests "com.example.IncomeTaxEngineTest" \
  --tests "com.example.FinalRegressionTest" \
  --tests "com.example.WhatsAppShareHelperTest" \
  --tests "com.example.FinancialCalculatorsTest" \
  --console=plain
```

Or run them individually:

```bash
gradle :app:testDebugUnitTest --tests "com.example.IncomeTaxEngineTest" --console=plain
gradle :app:testDebugUnitTest --tests "com.example.FinalRegressionTest" --console=plain
gradle :app:testDebugUnitTest --tests "com.example.WhatsAppShareHelperTest" --console=plain
gradle :app:testDebugUnitTest --tests "com.example.FinancialCalculatorsTest" --console=plain
```

### D. Combined 12-Suite Release-Gate Command (Recommended for Final Sign-Off)

```bash
gradle :app:testDebugUnitTest \
  --tests "com.example.IncomeTaxContainmentTest" \
  --tests "com.example.IncomeTaxUiAndPdfTest" \
  --tests "com.example.ProductRestructuringTest" \
  --tests "com.example.PostRestructuringQaVerificationTest" \
  --tests "com.example.NexzyDesignSystemAndRedesignTest" \
  --tests "com.example.PdfGeneratorTest" \
  --tests "com.example.BiometricSecurityTest" \
  --tests "com.example.FirebaseAppCheckSecurityTest" \
  --tests "com.example.IncomeTaxEngineTest" \
  --tests "com.example.FinalRegressionTest" \
  --tests "com.example.WhatsAppShareHelperTest" \
  --tests "com.example.FinancialCalculatorsTest" \
  --console=plain
```

---

## 5. Capturing Reports & Triaging Failures

### Report Locations
- **Consolidated HTML Report:** `app/build/reports/tests/testDebugUnitTest/index.html`
- **Per-Suite JUnit XML Results:** `app/build/test-results/testDebugUnitTest/TEST-com.example.<SuiteName>.xml`

Archive reports immediately after the combined 12-suite run:
```bash
mkdir -p qa-artifacts/test-results qa-artifacts/test-report
cp app/build/test-results/testDebugUnitTest/TEST-*.xml qa-artifacts/test-results/
cp -r app/build/reports/tests/testDebugUnitTest/* qa-artifacts/test-report/
```

### How to Distinguish Dependency/Environment Failures vs. Real Test/Code Failures

| Classification | Console & XML Indicators | Required Action |
|---|---|---|
| **Environment / Dependency Failure** | 1. Gradle fails before `:app:testDebugUnitTest` with `Could not resolve` / `Received status code 429` / `UnknownHostException`, **OR**<br>2. JUnit reports `SuiteName > classMethod FAILED` with `0` test methods executed and stack trace `MavenArtifactFetcher.java:129` -> `HttpURLConnection.java` (HTTP 429/403/503/timeout). | Fix network/proxy/cache on the runner (`~/.m2/repository` pre-seed or retry), then re-run. **Do not count as test pass or code defect.** |
| **Genuine Application or Test Failure** | Sandbox initializes cleanly, individual `@Test` method names execute and appear in `TEST-*.xml` with `<failure>` or `<error>` (e.g., `AssertionError` on UI tag, missing `performScrollTo()`, `PdfGenerator` failure, or business logic assertion). | Inspect the XML `<failure>` stack trace and fix the underlying defect (or stale test expectation if verified) before authorizing Prompt 8D. |

---

## 6. CI Assessment & Optional GitHub Actions Proposal

- **Current Repository CI Status:** Inspected the entire workspace root (`/`); **no `.github/` directory or CI workflow exists in the repository**.
- **Assessment:** Because no existing workflow is present and Prompt 8G prohibits adding a new workflow without approval, **no workflow file was created**.
- **Recommended CI Option (Proposed for Approval):** A manual-dispatch (`workflow_dispatch`) + PR workflow on `ubuntu-latest` using `actions/setup-java@v4` (Temurin JDK 21), `android-actions/setup-android@v3`, `gradle/actions/setup-gradle@v4` (`gradle-version: 9.3.1`), and `~/.m2/repository/org/robolectric` caching can run all 12 suites cleanly without touching `app/build.gradle.kts` or production code:

```yaml
# Proposed only — NOT committed (requires explicit approval to add under .github/workflows/)
name: Android Robolectric QA
on:
  workflow_dispatch:

jobs:
  robolectric-qa:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
      - uses: android-actions/setup-android@v3
      - name: Install Android SDK 36.1
        run: sdkmanager "platforms;android-36.1" "build-tools;36.0.0" "platform-tools"
      - uses: actions/cache@v4
        with:
          path: ~/.m2/repository/org/robolectric
          key: robolectric-4.16.1-sdk36-${{ runner.os }}
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: 9.3.1
      - name: Run 8 Blocked + 4 Regression Suites
        run: |
          gradle :app:testDebugUnitTest \
            --tests "com.example.IncomeTaxContainmentTest" \
            --tests "com.example.IncomeTaxUiAndPdfTest" \
            --tests "com.example.ProductRestructuringTest" \
            --tests "com.example.PostRestructuringQaVerificationTest" \
            --tests "com.example.NexzyDesignSystemAndRedesignTest" \
            --tests "com.example.PdfGeneratorTest" \
            --tests "com.example.BiometricSecurityTest" \
            --tests "com.example.FirebaseAppCheckSecurityTest" \
            --tests "com.example.IncomeTaxEngineTest" \
            --tests "com.example.FinalRegressionTest" \
            --tests "com.example.WhatsAppShareHelperTest" \
            --tests "com.example.FinancialCalculatorsTest" \
            --console=plain
      - uses: actions/upload-artifact@v4
        if: always()
        with:
          name: robolectric-qa-reports
          path: |
            app/build/test-results/testDebugUnitTest/
            app/build/reports/tests/testDebugUnitTest/
```

---

## 7. Release-Gate Reminder

- **Blocked Suites:** All 8 SDK-36 Robolectric suites remain **unexecuted** at runtime due to the container's Maven Central HTTP 429 rate limit.
- **Prompt 8D:** **NOT AUTHORIZED** until the combined 12-suite command above passes 100% on an unthrottled machine or CI runner and XML/HTML test reports are verified.
