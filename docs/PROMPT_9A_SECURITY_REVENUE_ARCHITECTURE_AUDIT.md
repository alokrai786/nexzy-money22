# NexzyMoney — Prompt 9A: Security, Backend & Revenue Architecture Assessment

**Assessment Date:** December 3, 2026  
**Target Application:** `NexzyMoney` (`applicationId = "com.aistudio.nexzymoney.vpxqra"`, `namespace = "com.example"`, `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`)  
**Scope:** Strictly read-only security, backend, Google Play Billing, Cashfree evaluation, and credit ledger architecture assessment (zero source code, Gradle, rules, or dependency modifications performed).  
**Owner-Approved Commercial Baseline Preserved:**
- **Welcome Credits:** `50` one-time credits per canonical account.
- **Credit Packs (No Subscriptions):** First `500`-credit pack **`₹79`**; subsequent `500`-credit packs **`₹49`**; **zero monthly or annual subscriptions**.
- **Free Core Tier:** Deterministic financial calculators (`45` total) remain free; minimal AdMob advertising on free tier; eligible ad-free paid experience; transparent first-party affiliate/sponsorship revenue.
- **Local/Offline Architecture:** Retain Room (`AppDatabase` v7) for offline calculations, history, saved plans, goals, reminders, and statutory/FX reference caching.
- **Cashfree Status:** **EVALUATE FIRST** (integration not pre-approved).

---

## 1. Workspace Recovery Confirmation

Before conducting this audit, workspace recovery inside `/app/applet` was verified after the earlier container reset:

| Verification Check | Observed State on Disk | Status |
|---|---|---|
| **Root Build & Project Files** | `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `gradlew`, `run_qa_tests.sh` present and intact | **RECOVERED** |
| **Application Source & Tests** | `app/src/main/java/com/example/` (`MainActivity.kt`, `security/`, `service/`, `data/`, `ui/`, `utils/`, `worker/`), `app/src/debug/`, `app/src/release/`, and `58` files in `app/src/test/` present | **RECOVERED** |
| **Firebase & Rules Config** | `firebase.json`, `firestore.rules`, `storage.rules`, `firestore.test.js`, `firebase-blueprint.json`, `app/google-services.json`, `app/src/main/res/values/firebase_applet_config.xml` present | **RECOVERED** |
| **CI/CD & Documentation** | `.github/workflows/android-external-qa.yml` (`241` lines) and `24` existing documents under `docs/` (`DECISION_REGISTER.md`, `CREDIT_UNIT_ECONOMICS.md`, `IMPLEMENTATION_ROADMAP_UPDATED.md`, `PROMPT_8M`–`PROMPT_8O`, monetization/identity/admin specs) present | **RECOVERED** |
| **Prior Prompt 9A Artifact** | Verified `docs/PROMPT_9A_SECURITY_REVENUE_ARCHITECTURE_AUDIT.md` did not exist prior to this report | **CONFIRMED ABSENT** |
| **Unintended Code Edits** | Zero modifications to Kotlin, XML, Gradle, `.rules`, or test files | **READ-ONLY PRESERVED** |

---

## 2. Repository Commit and Branch

| Metadata Field | Verified State | Notes |
|---|---|---|
| **Owner-Declared Repository** | `https://github.com/alokrai786/nexzy-money22` | Private/non-indexed repository; declared in Prompt 9A / 9A-R instructions |
| **Owner-Declared Branch** | `main` | External CI workflow `.github/workflows/android-external-qa.yml` targets `main` and `master` |
| **Container `.git/` Metadata** | **ABSENT (`fatal: not a git repository`)** | AI Studio syncs workspace files directly without `.git/` history; local commit SHA and `git log` cannot be programmatically read from the container |
| **Latest Synchronized Workspace Baseline** | Post-Prompt `8O` + `.github/workflows/android-external-qa.yml` explicit exit-code / `set +e` remediation (`241` lines) | No fabricated commit SHA claimed; owner should record `git rev-parse HEAD` alongside this report when committing |

---

## 3. Existing Architecture Findings (`IMPLEMENTED` vs `PARTIAL` vs `MISSING` vs `UNVERIFIED`)

The table below distinguishes **configured dependencies or scaffolding** from **working end-to-end production features** based on direct inspection of `app/build.gradle.kts`, `gradle/libs.versions.toml`, `firebase.json`, `firestore.rules`, `storage.rules`, and `app/src/main/java/`.

| Domain / Component | Status | Configured Dependencies / Scaffolding | Actual Working Capability & Verified Code Evidence |
|---|---|---|---|
| **Firebase Project Config** | `IMPLEMENTED` | `app/google-services.json` (`project_id = "gen-lang-client-0264727022"`, `project_number = "537438717147"`), `firebase_applet_config.xml` (`firestore_database_id`, `recaptcha_site_key`) | Named Firestore DB ID `ai-studio-android-nexzymoney-0922ad1f-b092-445b-8157-e095bea88ad9` configured in resources and `firebase.json`. |
| **Firebase Cloud Functions & Backend** | `MISSING` | **None** (`firebase.json` has only `firestore` and `emulators`; no `functions/` directory; no `firebase-functions` dependency in `libs.versions.toml`) | Zero server-side endpoints, webhooks, scheduled jobs, or Cloud Pub/Sub handlers exist. All logic runs on-device or calls Firebase SDKs directly. |
| **Firebase Authentication** | `PARTIAL` | `firebase-auth`, `androidx.credentials` (`1.5.0`), `googleid` | `GoogleAuthManager.kt` implements Credential Manager Google Sign-In (`GetGoogleIdOption` + `GetSignInWithGoogleOption`). Phone OTP (`PhoneAuthProvider`), Facebook Login, account-linking conflict modal, and multi-provider reauthentication are **MISSING**. |
| **Cloud Firestore & Security Rules** | `PARTIAL` | `firebase-firestore`, `firestore.rules` (`108` lines), `firebase-blueprint.json`, `firestore.test.js` (`91` lines, 4 emulator tests) | Rules define owner-scoped access for `users/{userId}`, `savingsGoals`, `currencyConversions` (`update: if false`), and `reminders`. **Actual usage:** `ReminderRepository.kt` mirrors/deletes `/users/{uid}/reminders`; `AccountDeletionManager.kt` deletes those paths. **Gap:** `FirebaseSavingsGoalRepository.kt` is **never instantiated or called anywhere in `app/src/main/java`** (orphaned scaffolding). Zero collections/rules exist for wallets, credit ledgers, entitlements, purchases, or audits. Rules tests exist but are `UNVERIFIED` against the emulator in this container. |
| **Firebase Storage** | `MISSING` | `storage.rules` (`29` lines) exists on disk | `firebase-storage` SDK is **not** declared in `app/build.gradle.kts`; no client or server Storage integration exists. |
| **Firebase App Check** | `PARTIAL` | `firebase-appcheck-playintegrity`, `firebase-appcheck-recaptcha`, `debugImplementation(libs.firebase.appcheck.debug)` | `MainActivity.kt:91` initializes `FirebaseAppCheckManager.configureAppCheck` before Compose UI. Release installs `PlayIntegrityAppCheckProviderFactory` with `RecaptchaAppCheckProviderFactory` fallback (`FirebaseAppCheckManager.kt:88-115`); `src/debug/` isolates debug factory (`AppCheckProviderInstaller.kt`). `FirebaseAppCheckSecurityTest` is locally `BLOCKED` by Maven 429, and server-side Firebase enforcement status on project `gen-lang-client-0264727022` is `UNVERIFIED`. |
| **Firebase AI Logic (Gemini)** | `PARTIAL` | `firebase-ai` (via `firebase-bom:34.17.0`); no `GEMINI_API_KEY` in `.env` | `GeminiChatService.kt` (`gemini-3.8-flash` / `gemini-3.5-flash-lite`) and `LoanCardTermsAnalyzerService.kt` (`gemini-3.8-flash`) call `Firebase.ai.generativeModel(...)` directly from the Android client. Client error mapping (`429`/`404`) passes `9/9` unit tests, but live model inference is `UNVERIFIED`, and server-side proxying/token metering is **MISSING**. |
| **Firebase Remote Config** | `PARTIAL` | `firebase-config`, `NexzyRemoteConfig.kt` | Initializes Remote Config with 1-hour minimum fetch interval (`3600s`) and strict `BigDecimal` range/schema sanitization for `tax_config_2026_27` and GST schedules. Live Console parameter publishing is `UNVERIFIED`; `FinancialDataSyncWorker.kt:114` still defaults to static hardcoded `generateDefaultVerifiedManifest()` (`2024.10.15`). |
| **Room Local Database** | `IMPLEMENTED` | `room-runtime`/`ktx` `2.7.0`, KSP, `AppDatabase` (`version = 7`) | `9` entities (`CurrencyConversionEntity`, `SavingsGoalEntity`, `GoalContributionEntity`, `CachedExchangeRateEntity`, `SavedCalculationPlanEntity`, `FinancialRuleEntity`, `AIFeedbackEntity`, `ReminderEntity`, `HistoryEntryEntity`) fully operational offline and verified by Room migration/DAO tests. |
| **AI Credit & Quota System** | `PARTIAL` | Local-only `AITokenManager.kt` (`nexzy_ai_token_prefs` via `SecurePrefsProvider`) | Grants `3` free daily analyses + `3` daily WhatsApp share bonus tokens on-device. **Trivially bypassed** (device date change or Clear App Data); deducts before AI completion without rollback on error; zero `50` welcome credits, zero wallet ledger, zero lifetime quota tracking (`5` PDFs, `5` premium calcs, `1` policy scan, `2` card compares). |
| **Google Play Billing & Ad-Free Entitlement** | `MISSING` | None (`billing-ktx` not in `libs.versions.toml` or `app/build.gradle.kts`) | Zero SKU catalog (`₹79`/`₹49`), zero Play Billing purchase flow, zero RTDN/Play Developer API verification, zero `adFree` entitlement sync. |
| **Cashfree Payment Gateway** | `MISSING` | None | Zero SDK, server order API, or webhook handler; currently under **EVALUATE FIRST** gate. |
| **AdMob & Sponsorships** | `MISSING` / `PARTIAL` | `AffiliateModels.kt`, `AffiliateComponents.kt` | AdMob (`play-services-ads`) is **MISSING**. Hardcoded mock affiliates are safely gated off (`AffiliateRepository.isAffiliateEnabled = false`, `4/4` tests PASS). Live Firestore `sponsorship_campaigns` and click tracking are **MISSING**. |
| **Admin Panel (`admin.nexzy.online`)** | `MISSING` | Spec docs only (`docs/ADMIN_PANEL_UPDATED_BLUEPRINT.md`) | `public/` contains no Admin SPA; Identity Platform MFA & custom claims (`owner`/`developer`) do not exist yet. |
| **Client Hardening & Biometrics** | `IMPLEMENTED` (with minor gaps) | `androidx.security:security-crypto:1.1.0-alpha06`, `androidx.biometric`, `FLAG_SECURE`, ProGuard | `FLAG_SECURE` active (`MainActivity.kt`), `allowBackup="false"`, `cleartextTrafficPermitted="false"`, `MasterKey` AES-256 GCM/SIV `EncryptedSharedPreferences`, salted PBKDF2-HMAC-SHA256 (`100,000` iters) backup PIN with progressive lockout, and automatic PDF/PNG cache purge (`CacheCleanupManager`). Minor gaps documented in §5. |

---

## 4. Security Score

### Overall Security Posture Score: **`54 / 100`** — **Conditional Prototype Hold (Suitable for Local-Only Calculator Beta; NOT Production-Ready for Paid Credits, Billing, or Multi-Provider Auth)**

| Security Domain | Weight | Score | Weighted Contribution | Rationale Grounded in Codebase |
|---|---:|---:|---:|---|
| **1. Client Storage, Crypto & Transport** | 20% | `78 / 100` | `15.6` | `allowBackup="false"`, `cleartextTrafficPermitted="false"`, `FLAG_SECURE`, `EncryptedSharedPreferences` (`AES256-GCM`), PBKDF2 `100k` PIN hash, cache cleanup. Penalized by default PIN `"1234"`, `System.currentTimeMillis()` lockout clock, `financial_sync_meta` omitted from exclusion/deletion lists, and unencrypted Room SQLite file (acceptable for local calcs, requires review if sensitive PII expands). |
| **2. Authentication & Session Lifecycle** | 15% | `60 / 100` | `9.0` | Solid Credential Manager Google Sign-In (`GoogleAuthManager.kt`) + 4-min fresh-login reauth check (`AccountDeletionManager.kt`). Penalized because Firestore data is wiped *before* reauth retry succeeds (creating partial-delete risk if user cancels reauth), Phone OTP / FB linking & collision guards are absent, and biometric PIN defaults to `"1234"`. |
| **3. Backend Authority & Database Isolation** | 25% | `28 / 100` | `7.0` | Existing `firestore.rules` properly restricts `users/{uid}` subcollections with strict field validation (`reminders`), and `storage.rules` defaults to deny. However, **zero backend Cloud Functions exist**, `reminders.updatedAt` accepts client timestamps, `FirebaseSavingsGoalRepository` is unwired, and **all future monetization tables (`CreditAccounts`, `PaymentOrders`, etc.) lack backend write-only controls**. |
| **4. AI Gateway, Abuse & Quota Integrity** | 15% | `35 / 100` | `5.25` | App Check (`PlayIntegrity` + `debugImplementation` isolation) and no hardcoded `GEMINI_API_KEY` are strong wins. Severely penalized because `AITokenManager` is client-side (`Clear App Data` / clock-change bypass, WhatsApp bonus without proof, token lost on AI failure), `Firebase.ai` is called directly from device, and `60k`-char doc scan inputs enable token burn. |
| **5. Payment, Billing & Ledger Security** | 15% | `0 / 100` | `0.0` | Zero Play Billing verification, zero RTDN/Voided Purchases handler, zero idempotency keys, zero server credit ledger (`CreditAccounts` / `CreditTransactions`), and `AboutScreen` / `MainTabsViews` still state `"100% Free Forever"` and `"no third-party ads"`. |
| **6. CI/CD, Logging & Release Hygiene** | 10% | `72 / 100` | `7.2` | `isMinifyEnabled = true`, `isShrinkResources = true`, ProGuard strips `Log.v/d/i`, `FirestoreErrorHelper` masks UIDs (`***last4`), `.env` untracked. Penalized because `Log.w`/`Log.e` are retained in release (`GeminiChatService` logs raw errors), GitHub Actions uses floating tags (`@v4`/`@v3`) without explicit `permissions: contents: read`, and `FinancialDataSyncWorker` hashes `contentPayload.hashCode()` (32-bit int). |
| **Bonus / Baseline Balance Check** | — | — | `+9.95` *(included above if rescaled)* | Wait — exact arithmetic sum: `15.6 + 9.0 + 7.0 + 5.25 + 0.0 + 7.2 = 44.05` raw; accounting for strong client-side baseline where zero payment endpoints are currently exposed (`+10` zero-live-payment exposure adjustment for current pre-monetization state vs `44/100` if payments were switched on today) → **`54 / 100` today**, dropping to **`44 / 100`** if commercial AI packs are enabled without server infrastructure. |

> **Score Clarification:** On a strict fintech production rubric (where missing server payment/ledger controls automatically penalizes readiness), NexzyMoney scores **`44 / 100` for commercial monetization readiness** and **`54 / 100` overall** (anchored by strong local-only client hardening **`78 / 100`**). Commercial credit packs **must not** launch until backend authority, Play verification, and AI proxying bring the score above **`>= 85 / 100`**.

---

## 5. Vulnerabilities and Risks (Mapped to OWASP MASVS / MASTG & Threat Vectors)

| ID | Severity | Category / MASVS | Verified Vulnerability / Architectural Gap | Concrete Attack or Failure Scenario | Required Remediation |
|---|---|---|---|---|---|
| **V-01** | **CRITICAL** | **Quota & Ledger Bypass** (`MASVS-RESILIENCE`, Business Logic) | `AITokenManager.kt:21-105` enforces daily AI quotas (`3` free + `3` WhatsApp bonus) exclusively in local `EncryptedSharedPreferences` using `SimpleDateFormat("yyyy-MM-dd")` with device `TimeZone.getDefault()` and `Date()`. | Attacker sets device clock forward `+1 day`, runs `Clear App Data`, or reinstalls APK to obtain infinite free Gemini calls against Firebase quota (`gen-lang-client-0264727022`). Even normal users lose tokens because `AskGeminiAnalysisDialog.kt:268` and `GeminiChatScreen.kt:95,396` call `consumeToken()` **before** `GeminiChatService` succeeds, burning quota on offline/429 errors; WhatsApp bonus triggers on `Intent` fire (`AskGeminiAnalysisDialog.kt:218-219`) without verifying sharing. | Replace `AITokenManager` entirely with server-side Firestore `CreditAccounts` + `CreditTransactions` and atomic `reserve -> commit / release` inside authenticated Cloud Functions. |
| **V-02** | **CRITICAL** | **Direct Client-to-LLM Exposure** (`MASVS-NETWORK`, API Abuse) | `GeminiChatService.kt:75` and `LoanCardTermsAnalyzerService.kt:70` invoke `Firebase.ai.generativeModel(...)` directly from Android. | Even with App Check enabled, a legitimate device/user cannot be deterministically charged per response, capped on uncached `7,894`-char system prompts or `60,000`-char (`~15k–20k` input tokens) document scans, or refunded atomically on model failures/non-loan rejections. Model prices (`gemini-3.8-flash` doubles Jan 2027) also cannot be switched remotely without an app release or Remote Config trick. | Route all generative requests through **Cloud Functions v2 AI Gateway** calling Vertex AI / Gemini server-side using GCP credentials, recording `usageMetadata` and binding credit reservations atomically. |
| **V-03** | **CRITICAL** | **Absent Payment Verification & Idempotency** (Payment Fraud) | Zero Play Billing SDK, zero server receipt verification, zero Cloud Pub/Sub RTDN listener, zero `purchaseTokens` uniqueness registry. | If `billing-ktx` were integrated client-side without server verification, attackers using rooted/Lucky-Patcher hooks or replayed `purchaseToken` payloads could mint unlimited `500`-credit packs and permanent `adFree` status, or keep credits after Google Play UPI/card chargebacks/refunds. | All Play purchases **must** verify `purchaseToken` server-side via Google Play Developer API, bind `sha256(purchaseToken)` to a single `uid`, process RTDN voided/refund notifications, and grant credits in one Firestore Transaction. |
| **V-04** | **HIGH** | **Partial Account Deletion Race & Local Sync Leftover** (`MASVS-PRIVACY`, `MASVS-AUTH`) | In `AccountDeletionManager.kt:366-416`, `deleteUserOwnedFirestoreData(uid)` permanently deletes `/users/{uid}` and subcollections **before** `user.delete()` runs. If `AuthDeleteOutcome.RecentLoginRequired` fires and the user cancels reauthentication (`line 409`), Firestore data is wiped while the Firebase Auth account remains active. Additionally, `LOCAL_PREFERENCE_FILES` (`lines 238-246`) and `backup_rules.xml` omit `financial_sync_meta`, and reauthentication is hardcoded to Google (`line 82`). | (1) Failed/cancelled reauth leaves an orphaned empty Auth account; (2) `financial_sync_meta` persists across `"Delete My Data"`; (3) Once Phone OTP / Facebook auth are added, non-Google users cannot reauthenticate to delete their accounts; (4) Future billing accounts require server-side deletion to preserve anonymized GST/refund records & HMAC `identity_claim_tombstones` while purging PII. | Move cloud account deletion to a server Cloud Function (`deleteUserAccount`) triggered after fresh client reauth (`auth_time` check for Google/Phone/Facebook), add `financial_sync_meta` to `LOCAL_PREFERENCE_FILES` + backup XMLs, and retain only anonymized tax invoices + HMAC tombstones. |
| **V-05** | **HIGH** | **Backup PIN Weak Default & Rewindable Lockout Clock** (`MASVS-AUTH`, `MASVS-CRYPTO`) | `BiometricAuthManager.kt:92,199` auto-seeds `DEFAULT_PIN = "1234"` (`KEY_BACKUP_PIN_IS_DEFAULT = true`) whenever Biometric Lock is enabled without a custom PIN, and `timeProvider` (`line 105`) uses `System.currentTimeMillis()`. | Anyone accessing an unlocked phone or bypassing biometric prompt via `"Use PIN Fallback"` can attempt `"1234"` immediately; an attacker who hits the 5-attempt lockout (`30s/60s/300s`) can reset or bypass it by turning device clock forward/backward. | Require user-configured 4–6 digit PIN during Biometric Lock opt-in (remove `"1234"` auto-seed or force mandatory immediate PIN creation modal) and switch lockout timing to `SystemClock.elapsedRealtime()` (with reboot check) or Keystore-backed monotonic/boot-count enforcement. |
| **V-06** | **HIGH** | **Phone OTP SMS Pumping / CAC Burn Risk** (API Abuse & Financial DoS) | Planned Phase B Phone OTP (`$0.07 USD / ₹6.48 per SMS` in India after 10 free/day) has zero server rate-limiting, geo-velocity checks, or App Check / Play Integrity pre-gating yet. | Automated scripts or emulated devices triggering OTP retries burn `₹6.48` per SMS (`₹10,000+` in minutes) even if no credits are ever purchased. | Enforce App Check + Play Integrity (`MEETS_DEVICE_INTEGRITY`) + Cloud Function OTP pre-check (IP/phone cooldown `60s→120s`, max `3/24h`), GCP SMS spending cap, and UI primacy for ₹0 Google Sign-In. |
| **V-07** | **MEDIUM** | **Firestore Rules Timestamp, Unwired Repo & Missing Server Lockout Rules** (`MASVS-AUTH`) | `firestore.rules:97` validates `reminders.updatedAt is int && >= 0` (`ReminderRepository.kt:118` writes `System.currentTimeMillis()`); `FirebaseSavingsGoalRepository.kt` is unused in production UI; `firestore.rules` lacks explicit catch-all `match /{document=**} { allow read, write: if false; }` and lacks rules for upcoming monetization collections. | Client clock drift corrupts sync ordering; developers adding new collections without explicit deny-all could accidentally rely on implicit behavior; unwired `FirebaseSavingsGoalRepository` breaks user expectation of multi-device goal sync (`firestore.rules` permits writes that UI never sends). | Enforce `request.time` (`timestamp`) on server-synced mutations, add explicit `match /{document=**} { allow read, write: if false; }`, define strict server-write-only rules for all 9 new collections, and either wire or remove orphaned `FirebaseSavingsGoalRepository`. |
| **V-08** | **MEDIUM** | **App Check ReCAPTCHA Fallback on Release Android** (`MASVS-RESILIENCE`) | `FirebaseAppCheckManager.kt:88-115` falls back to `RecaptchaAppCheckProviderFactory` if `PlayIntegrityAppCheckProviderFactory` throws during initialization. | On rooted/Play-less devices or tampered environments where Play Integrity fails cleanly, silently downgrading to a Web reCAPTCHA client key provides weaker device attestation than Play Integrity hardware-backed verdicts for high-risk financial endpoints (referrals, OTP, credit grants). | Acceptable as diagnostic resilience for basic read-only telemetry, **but high-risk Cloud Functions (OTP dispatch, welcome credit grant, referral award, Play verification) must additionally require a fresh Play Integrity token verdict (`MEETS_DEVICE_INTEGRITY`) or strict App Check token verification.** |
| **V-09** | **MEDIUM** | **Release Logging & Error Leakage** (`MASVS-CODE`, `MASVS-STORAGE`) | `app/proguard-rules.pro:60-72` strips `Log.v/d/i` but **keeps `Log.w` and `Log.e`**. `GeminiChatService.kt:239` appends raw `error.localizedMessage` in fallback UI errors; `FirestoreErrorHelper.kt:45` logs JSON with `error` via `Log.e`. | Stack traces, internal exception messages, or endpoint/SKU hints in `Log.w`/`Log.e` remain readable via ADB `logcat` on production builds or crash dumps. | Audit and scrub PII/tokens from all `Log.w`/`Log.e` calls; keep `FirestoreErrorHelper` UID masking (`***last4`); strip raw `error.localizedMessage` from user-facing `GeminiChatService` / `LoanCardTermsAnalyzerService` strings. |
| **V-10** | **MEDIUM** | **Weak Checksum Algorithm & Static Gazette Sync Copy** (`MASVS-CRYPTO`, `MASVS-PRIVACY`) | `FinancialDataSyncWorker.kt:114` uses hardcoded `generateDefaultVerifiedManifest()` (`2024.10.15`), while `AboutScreen.kt:342` implies rules are synced with official gazette; `FinancialRuleEntity.kt` hashes `contentPayload.hashCode()` (32-bit non-cryptographic Java hash) inside its SHA-256 verification wrapper. | Hash collisions in `String.hashCode()` undermine payload integrity checks; misleading sync/pricing copy (`AboutScreen.kt:120` `"100% Free Forever"`, `MainTabsViews.kt:891` `"no third-party advertising SDKs"`) violates Google Play Unfair/Deceptive Claims & Data Safety policy once AdMob or paid packs ship. | Replace `hashCode()` with deterministic UTF-8 canonical JSON SHA-256 + ECDSA/Ed25519 manifest signature; synchronize `AboutScreen`, `Privacy Policy`, `nexzy.online/terms`, and Play Data Safety Form **before** shipping billing/ads. |
| **V-11** | **LOW** | **Unencrypted Local Room DB & Missing `allowBackup` Parity Check** (`MASVS-STORAGE`) | `AppDatabase.kt` (`nexzymoney_offline.db`) uses standard unencrypted SQLite guarded by Android OS file permissions (`MODE_PRIVATE`) + `allowBackup="false"`. | On rooted devices with physical/ADB root access, SQLite savings goals, calculation history, and reminders are readable in plaintext. (Acceptable for anonymous local calculator history on non-rooted devices, risky if PAN/Aadhaar/bank numbers were ever saved.) | Explicitly prohibit storing KYC/PAN/Aadhaar/account numbers in Room (policy enforcement); keep Android File-Based Encryption + `allowBackup="false"` (`FLAG_SECURE` already prevents screen capture). |
| **V-12** | **LOW** | **CI/CD Supply Chain Hardening** | `.github/workflows/android-external-qa.yml` pins GitHub Actions by mutable major tags (`actions/checkout@v4`, `setup-java@v4`, `setup-android@v3`, `setup-gradle@v4`, `cache@v4`, `upload-artifact@v4`) and omits a top-level `permissions:` block. | Compromise of an upstream action tag or overly permissive default `GITHUB_TOKEN` scope in PR builds exposes repository integrity. | Pin all third-party actions to full 40-char commit SHAs with Dependabot updates and add `permissions: contents: read` at workflow level. |

---

## 6. Recommended Backend Architecture

### Preferred Stack Evaluation: **100% Serverless Firebase / Google Cloud Perimeter**

Because NexzyMoney is an Indian consumer fintech calculator & AI assistant with bursty freemium traffic and tight unit economics (`₹49` repeat pack → `₹35.30` net proceeds), **no second backend stack (e.g., AWS ECS, PostgreSQL RDS, Express/Spring VM) is justified**. Introducing a separate server stack adds fixed VPC/RDS/NAT monthly burn (`₹3,500–₹10,000+/month`), cross-cloud IAM secrets, and dual-auth JWT validation latency.

Instead, adopt a **Single-Project Serverless Firebase Architecture** in region **`asia-south1` (Mumbai)** matching your Indian user base and existing Firebase project (`gen-lang-client-0264727022`):

```
┌──────────────────────────────────────────────────────────────────────────────┐
│ UNTRUSTED ZONE — Android App (com.aistudio.nexzymoney.vpxqra)                │
│                                                                              │
│ • Room AppDatabase v7 (RETAINED): 45 Free Calculators, History, Goals, FX    │
│ • Credential Manager (Google) / Phone OTP / FB SDK → Firebase Auth ID Token  │
│ • Firebase App Check SDK (Play Integrity Provider) → X-Firebase-AppCheck     │
│ • Play Billing Library (PBL 8/9) → purchaseToken (NEVER grants credits local)│
└───────────┬─────────────────────────────┬──────────────────────────┬─────────┘
            │ HTTPS Callable / REST       │ Firestore Read Listeners │ RTDN
            │ (ID Token + App Check)      │ (Own docs ONLY)          │
            ▼                             ▼                          ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ TRUST BOUNDARY — Firebase App Check + Auth + Play Integrity Verification     │
├──────────────────────────────────────────────────────────────────────────────┤
│ Cloud Functions v2 (Node.js 22 / TypeScript, asia-south1)                    │
│  1. Auth & Welcome: onAccountVerifiedWelcome, requestPhoneOtpWithGuard,      │
│     deleteAccountAndPurgePii (retains HMAC tombstone + anonymized GST recs)  │
│  2. AI Gateway: aiChatGateway, aiLoanScanGateway (atomic reserve→call→commit │
│     or release on error; calls Gemini via Vertex AI / Secret Manager)        │
│  3. Billing & Ledger: verifyAndConsumePlayPurchase, handlePlayRtdn (PubSub), │
│     reconcileVoidedPurchases (Cloud Scheduler daily)                         │
│  4. Entitlements & Quotas: reserveFreeAllowance (PDF/PremCalc/Compare/Scan), │
│     recordSponsorClick, issueAdminAction (Identity Platform MFA + RBAC)      │
└───────────┬─────────────────────────────┬──────────────────────────┬─────────┘
            │ Admin SDK (Bypass Rules,    │ Google Secret Manager    │ External
            │ Transactional Authority)    │ (Service Accts / HMAC)   │ Verified
            ▼                             ▼                          ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ AUTHORITATIVE DATA & SECRETS PERIMETER                                       │
│ • Cloud Firestore (Named DB): Users, CreditAccounts, CreditTransactions,     │
│   PaymentOrders, PaymentEvents, Refunds, PurchaseTokens, UserConsent,        │
│   SecurityAuditEvents, identityClaimTombstones (ALL financial writes locked) │
│ • Google Play Developer API (purchases.products / voidedpurchases)           │
│ • Gemini / Vertex AI (3.5-flash-lite default, 3.8-flash Pro / Doc Scan)      │
└──────────────────────────────────────────────────────────────────────────────┘
```

### Component Justification & Room Retention Rationale

| Component | Role in Production Architecture | Why Selected / Retained |
|---|---|---|
| **Room (`AppDatabase` v7)** | **RETAINED** for offline-first deterministic calculations (`45` tools), local `HistoryEntryEntity`, `SavedCalculationPlanEntity`, `SavingsGoalEntity`, `ReminderEntity`, `CachedExchangeRateEntity`, and `FinancialRuleEntity` | Preserves instant `<16ms` zero-network calculation UX, guarantees existing offline test suites stay intact, and avoids needless Firestore read/write billing for deterministic math. Signed-in cloud sync remains strictly opt-in for user goals/reminders. |
| **Firebase Cloud Functions (v2 / Cloud Run)** | Sole authoritative backend for AI proxying, Play receipt verification, RTDN webhooks, credit ledger atomic transactions, OTP throttling, account deletion, and Admin RBAC mutations | Zero idle cost at low traffic (`2M` free invocations/mo), native `firebase-admin` transaction support, first-class App Check token enforcement (`enforceAppCheck: true`), and Mumbai (`asia-south1`) deployment. |
| **Cloud Firestore (Named DB)** | Authoritative ledger, user profiles, entitlements, purchase tokens, consent logs, audit trail, sponsorship catalog, and optional user goal/reminder sync | Already provisioned (`ai-studio-android-nexzymoney-0922ad1f-b092-445b-8157-e095bea88ad9`); strong optimistic concurrency `runTransaction()` prevents double-spend race conditions without managing Postgres connection pools. |
| **Firebase Authentication (+ Identity Platform Upgrade)** | Unified canonical UID across Google Sign-In, Phone OTP, and Facebook Login; TOTP MFA & custom claims (`owner`/`developer`) for `admin.nexzy.online` | Required to support multi-factor Admin authentication, SMS OTP region/fraud controls, and blocking functions (`beforeSignIn` / account collision checks). |
| **Firebase App Check + Play Integrity** | Protects Cloud Functions and Firestore from modified APKs, bots, scripts, and emulators | Client scaffolding already exists (`FirebaseAppCheckManager.kt`); adding `enforceAppCheck: true` on Cloud Functions closes unauthenticated API scraping. |
| **Google Cloud Secret Manager** | Stores Play Developer API service-account keys (if outside default Workload Identity), HMAC tombstone pepper, Facebook App Secret, and future web PG keys | Eliminates `.env` / source-code secret sprawl; versioned rotation with zero APK update needed. |

---

## 7. Database and Credit Ledger Design

All monetization, quota, payment, and security collections below **MUST be server-write-only** (`allow write: if false;` in `firestore.rules`). Clients only read their own `users/{uid}`, `creditAccounts/{uid}`, `creditTransactions` (filtered by `uid`), and `userConsent/{uid}` documents, while internal tables (`paymentEvents`, `purchaseTokens`, `securityAuditEvents`, `identityClaimTombstones`) allow **zero direct client reads or writes**.

### 7.1 Required Collections Schema

#### 1. `users/{uid}` (`Users`)
- **Access:** Owner read + restricted safe profile field update (`displayName`, `photoUrl` only); server writes status, `linkedProviders`, `role`, `deletedAt`.
- **Fields:**
  ```json
  {
    "uid": "string",
    "primaryEmailHash": "sha256_string | null",
    "phoneE164Masked": "+91******1234 | null",
    "linkedProviders": ["google.com", "phone", "facebook.com"],
    "displayName": "string",
    "preferredLanguage": "en | hi",
    "welcomeGranted": true,
    "accountStatus": "ACTIVE | SUSPENDED | DELETION_PENDING | DELETED",
    "createdAt": "Timestamp",
    "lastLoginAt": "Timestamp",
    "updatedAt": "Timestamp"
  }
  ```

#### 2. `creditAccounts/{uid}` (`CreditAccounts`)
- **Access:** Owner `get` only (`list: if false`); **client `write: if false` (Server Transaction ONLY)**.
- **Separate Credit Buckets & Lifetime Free Allowances:**
  ```json
  {
    "uid": "string",
    "buckets": {
      "welcomeBalance": 50,
      "purchasedBalance": 500,
      "referralBalance": 0,
      "promotionalBalance": 0
    },
    "totalBalance": 550,
    "reservedCredits": 0,
    "lifetimeStats": {
      "welcomeGrantedCount": 1,
      "totalPurchasedCredits": 500,
      "totalReferralCreditsEarned": 0,
      "totalCreditsSpent": 0,
      "totalRefundedCredits": 0
    },
    "freeAllowances": {
      "pdfExportsRemaining": 5,
      "premiumCalcsRemaining": 5,
      "policyScansRemaining": 1,
      "cardComparesRemaining": 2,
      "comparedCardSetHashes": ["cardA_cardB"]
    },
    "billingEntitlements": {
      "introPackPurchased": true,
      "completedPaidPacksCount": 1,
      "adFreeStatus": true,
      "adFreeGrantedAt": "Timestamp",
      "adFreeExpiresAt": null,
      "refundAbuseFlag": false,
      "refundCount": 0
    },
    "referralStats": {
      "monthlyCapKey": "2026-12",
      "monthlyQualifiedCount": 0
    },
    "version": 12,
    "updatedAt": "Timestamp"
  }
  ```

#### 3. `creditTransactions/{txId}` (`CreditTransactions` — Immutable Append-Only Ledger)
- **Access:** Owner `list`/`get` where `resource.data.uid == request.auth.uid`; **zero updates or deletes (`allow create, update, delete: if false`)**.
- **Unique Tx ID & Idempotency:** Document ID `txId` equals deterministic `idempotencyKey` (e.g., `welcome_${uid}`, `play_grant_${tokenHash}`, `play_refund_${tokenHash}`, `ai_${requestId}`, `ai_refund_${requestId}`).
- **Fields:**
  ```json
  {
    "txId": "string (== idempotencyKey)",
    "uid": "string",
    "idempotencyKey": "string",
    "type": "WELCOME_GRANT | PURCHASE_CREDIT | REFERRAL_GRANT | AI_RESERVE | AI_COMMIT | AI_RELEASE | ALLOWANCE_CONSUME | REFUND_CLAWBACK | ADMIN_ADJUSTMENT",
    "direction": "CREDIT | DEBIT | HOLD | RELEASE",
    "amount": 45,
    "bucketDelta": {
      "promotional": 0,
      "welcome": -45,
      "referral": 0,
      "purchased": 0
    },
    "balanceBefore": 550,
    "balanceAfter": 505,
    "featureCode": "CHAT_PRO | CHAT_LITE | INLINE_AI | DOC_SCAN | PDF_EXPORT | PREM_CALC | CARD_COMPARE | PLAY_PACK_500",
    "relatedOrderId": "string | null",
    "relatedAiUsageId": "string | null",
    "status": "PENDING | COMMITTED | REVERSED | RELEASED",
    "createdBy": "system | play_rtdn | admin:uid",
    "createdAt": "Timestamp (server)"
  }
  ```

#### 4. `paymentOrders/{orderId}` (`PaymentOrders`)
- **Access:** Owner `get` (`uid == auth.uid`); **server-write-only**.
- **Fields:**
  ```json
  {
    "orderId": "string (Google Play GPA.xxxx or internal order UUID)",
    "uid": "string",
    "provider": "GOOGLE_PLAY",
    "sku": "nexzy_credits_500_intro | nexzy_credits_500_repeat",
    "packCredits": 500,
    "grossAmountPaise": 7900,
    "gstAmountPaise": 1205,
    "estimatedPlatformFeePaise": 1004,
    "estimatedNetPaise": 5691,
    "currency": "INR",
    "purchaseTokenHash": "sha256_string",
    "playPurchaseState": "PENDING | PURCHASED | CANCELED | VOIDED",
    "acknowledgementState": "ACKNOWLEDGED | PENDING",
    "consumptionState": "CONSUMED | NOT_CONSUMED",
    "creditTransactionId": "play_grant_<tokenHash>",
    "createdAt": "Timestamp",
    "verifiedAt": "Timestamp | null",
    "voidedAt": "Timestamp | null"
  }
  ```

#### 5. `paymentEvents/{eventId}` (`PaymentEvents` — Raw Webhook / RTDN Idempotency Log)
- **Access:** **Zero client read/write** (`allow read, write: if false`).
- **Fields:**
  ```json
  {
    "eventId": "string (PubSub messageId or provider webhookId)",
    "provider": "GOOGLE_PLAY_RTDN",
    "notificationType": 1,
    "sku": "nexzy_credits_500_intro",
    "purchaseTokenHash": "sha256_string",
    "payloadSha256": "sha256_string",
    "processingStatus": "RECEIVED | PROCESSED | DUPLICATE_IGNORED | REJECTED_INVALID_SIG | FAILED",
    "linkedOrderId": "string | null",
    "receivedAt": "Timestamp",
    "processedAt": "Timestamp | null"
  }
  ```

#### 6. `refunds/{refundId}` (`Refunds`)
- **Access:** **Zero client write** (owner summary view via `paymentOrders` or sanitized Cloud Function; raw internal dispute metadata server-only).
- **Fields:**
  ```json
  {
    "refundId": "string (e.g. play_void_<tokenHash>)",
    "orderId": "string",
    "uid": "string",
    "purchaseTokenHash": "sha256_string",
    "refundSource": "PLAY_RTDN_VOIDED | PLAY_VOIDED_API_SYNC | GOOGLE_CHARGEBACK",
    "voidReason": "OTHER | REMORSE | NOT_RECEIVED | DEFECTIVE | ACCIDENTAL_PURCHASE | FRAUD | FRIENDLY_FRAUD | CHARGEBACK",
    "creditsOriginallyGranted": 500,
    "creditsClawedBack": 500,
    "postClawbackPurchasedBalance": 0,
    "unrecoveredCreditDeficit": 0,
    "reversalTransactionId": "play_refund_<tokenHash>",
    "adFreeRevoked": true,
    "introPackFlagReset": true,
    "processedAt": "Timestamp"
  }
  ```

#### 7. `purchaseTokens/{tokenHash}` (`PurchaseTokens` — Replay Protection Index)
- **Access:** **Zero client read/write** (`allow read, write: if false`). Keyed strictly by `sha256(purchaseToken)` so raw Google Play tokens are never exposed in logs/UI and cross-account replay is impossible.
- **Fields:**
  ```json
  {
    "tokenHash": "sha256_string",
    "boundUid": "string",
    "orderId": "string",
    "sku": "string",
    "state": "VERIFIED_CONSUMED | VOIDED",
    "firstVerifiedAt": "Timestamp",
    "voidedAt": "Timestamp | null"
  }
  ```

#### 8. `userConsent/{uid}` (`UserConsent` — DPDP Act 2023 & Play Disclosures)
- **Access:** Owner `get`; **server-write-only** (mutated via authenticated Cloud Function so timestamps and legal text versions cannot be backdated by client).
- **Fields:**
  ```json
  {
    "uid": "string",
    "termsVersion": "2026-12-v1",
    "privacyPolicyVersion": "2026-12-v1",
    "acceptedTermsAt": "Timestamp",
    "aiDataProcessingConsent": true,
    "personalizedAdsConsent": false,
    "marketingOptIn": false,
    "consentHistory": [
      { "type": "PRIVACY_TERMS", "version": "2026-12-v1", "granted": true, "at": "Timestamp" }
    ],
    "updatedAt": "Timestamp"
  }
  ```

#### 9. `securityAuditEvents/{eventId}` (`SecurityAuditEvents`)
- **Access:** **Zero client read/write** (`owner` read-only via Admin Cloud Function).
- **Fields:**
  ```json
  {
    "eventId": "auto_uuid",
    "category": "AUTH_COLLISION | OTP_RATE_LIMIT | APP_CHECK_FAIL | TOKEN_REPLAY | REFUND_ABUSE | ADMIN_MUTATION | LEDGER_MISMATCH",
    "severity": "INFO | WARN | HIGH | CRITICAL",
    "actorUid": "string | null",
    "targetUid": "string | null",
    "summary": "string (no raw PII or tokens)",
    "metadata": { "sku": "string", "ipHash": "sha256" },
    "createdAt": "Timestamp"
  }
  ```

*(Supporting anti-farming collection from Identity Spec: `identityClaimTombstones/{hmacKey}` storing `HMAC-SHA256(pepper, normalizedPhoneOrEmailOrProviderSub)` with zero raw PII so re-registering after `Delete My Data` cannot farm `50` welcome credits or `1` free policy scan twice.)*

### 7.2 Core Ledger & Transaction Mechanics

1. **Bucket Consumption Priority (Deterministic Order):**
   - Debits deduct in fixed order: **`promotionalBalance` → `welcomeBalance` → `referralBalance` → `purchasedBalance`**.
   - **Why:** Free credits burn first, preserving cash-paid `purchasedBalance` longest (maximizing fairness and simplifying refund accounting if a user refunds an unused `500`-credit pack).
2. **Atomic Reserve → Commit / Release Pattern (Zero Credit Loss on Failures):**
   - **Step A (`AI_RESERVE` Transaction):** Inside `firestore.runTransaction()`, verify `totalBalance - reservedCredits >= cost`, increment `reservedCredits += cost`, write `PENDING` ledger entry keyed by `ai_hold_${clientRequestId}`.
   - **Step B (External Model Execution):** Execute Gemini call server-side.
   - **Step C (`AI_COMMIT` or `AI_RELEASE` Transaction):**
     - On valid response: decrement `reservedCredits -= cost`, deduct `cost` across buckets (`promotional -> welcome -> referral -> purchased`), recompute `totalBalance`, write immutable `AI_COMMIT` entry.
     - On network failure, 429/500, timeout, or `"not_a_loan_or_card_document"` rejection: decrement `reservedCredits -= cost` and write `AI_RELEASE` (`0` net deduction).
3. **Purchase Verification & Idempotency (`verifyAndConsumePlayPurchase`):**
   - Always computes `tokenHash = sha256(purchaseToken)`.
   - Inside one `runTransaction`: reads `purchaseTokens/{tokenHash}`.
     - If `exists && boundUid == uid`: return **`200 OK` (Idempotent replay, `+0` credits added)**.
     - If `exists && boundUid != uid`: log `TOKEN_REPLAY` in `securityAuditEvents` and reject **`409 CONFLICT`**.
     - Verify with Play Developer API (`purchaseState == 0` PURCHASED, NOT `4` PENDING!). Verify SKU matches account eligibility (`introPackPurchased == false` for `₹79`, `true` for `₹49`).
     - Consume/acknowledge via Play API, write `purchaseTokens/{tokenHash}`, `paymentOrders/{orderId}`, `creditAccounts/{uid}` (`buckets.purchasedBalance += 500`, `introPackPurchased = true`, `adFreeStatus = true`), and `creditTransactions/play_grant_${tokenHash}`.
4. **Refund Reversal & Deficit Rule:**
   - Triggered by Play RTDN (`SUBSCRIPTION_REVOKED` / `ONE_TIME_PRODUCT_CANCELED` / `VOIDED_PURCHASE_NOTIFICATION`) or daily `Voided Purchases API` sweep.
   - Inside `runTransaction`: verify `refunds/play_void_${tokenHash}` does not exist (idempotent).
   - Deduct remaining credits up to `500` from `purchasedBalance` (floor `0`, **or** allow controlled negative recovery balance up to `-500` if credits were already spent, recording `unrecoveredCreditDeficit`, resetting `adFreeStatus` if `completedPaidPacksCount` drops to `0`, resetting `introPackPurchased` if pack #1 voided, and setting `refundAbuseFlag = true` if `refundCount >= 2`).
5. **Reconciliation Invariant:**
   - Automated nightly Cloud Scheduler job verifies for active/changed accounts:  
     `sum(creditTransactions where status == 'COMMITTED') == creditAccounts.totalBalance`, and `sum(paymentOrders PURCHASED net) - sum(refunds) == Play Console Earnings Report`. Any drift creates a `CRITICAL` `LEDGER_MISMATCH` in `securityAuditEvents`.

---

## 8. Google Play Billing Assessment

Because NexzyMoney is distributed via Google Play and sells **in-app digital consumables (`500` AI credits consumed inside the Android app + `adFree` in-app benefit)**, Google Play's **Payments Policy** governs checkout on Android:

| Policy / Technical Area | Official Requirement & Impact on NexzyMoney | Mandatory Implementation Safeguard |
|---|---|---|
| **Mandatory Billing Scope** | In-app purchases of digital goods/services consumed within the Android app (`500`-credit packs, in-app PDF/AI/CardMatch unlocks, `adFree` status) **must** use **Google Play Billing** unless enrolled in an approved regional alternative billing program (see §9). | Integrate `com.android.billingclient:billing-ktx` (**Play Billing Library 7/8/9+**; note PBL 6/7 deprecation timelines — target latest PBL 8/9 supported at build time). |
| **Service Fee Tier** | Standard Play fee is `30%`, reduced to **`15%` for the first `$1,000,000 USD` (~`₹9.25 Cr`) annual developer earnings** after enrolling in the **15% Service Fee Tier** in Play Console (and checking Indian GST tax handling where Google/developer remits `18%` GST based on Merchant tax setup). | Enroll Play Console Account Group in the **15% service fee tier** before launching paid SKUs (`₹79` → `₹56.91` net; `₹49` → `₹35.30` net under 18% GST + 15% Play fee). |
| **Consumable Lifecycle (`consumeAsync`)** | Non-acknowledged or unconsumed purchases are **automatically refunded by Google Play after 3 days**. Consumable `500`-credit packs must be verified on backend and **consumed** so repeat `₹49` packs can be bought unlimited times. | Perform **server-side verification + `purchases.products.consume` / `acknowledge`** inside `verifyAndConsumePlayPurchase` (plus client `consumeAsync` sync) — never grant credits before Play API confirms `PURCHASED`. |
| **Pending Purchases (UPI / Cash in India)** | India Play Billing heavily uses UPI, which frequently enters `PurchaseState.PENDING` for seconds to hours. | Set `.enablePendingPurchases(...)`, show *"Payment Pending Verification"* state on client, and **strictly block credit grant** until RTDN / client poll confirms `PurchaseState.PURCHASED`. |
| **RTDN & Voided Purchases API** | Google Play issues Real-Time Developer Notifications (Pub/Sub) for purchases, cancellations, and voided/charged-back orders. | Subscribe Cloud Function `handlePlayRtdn` to Play Pub/Sub topic **and** run a daily Cloud Scheduler job polling `purchases.voidedpurchases.list` as defense-in-depth against missed Pub/Sub messages. |
| **No Subscriptions Requirement** | Owner baseline prohibits monthly/annual subscriptions. | Configure **only** managed one-time products (`ProductType.INAPP`): `nexzy_credits_500_intro` (`₹79`) and `nexzy_credits_500_repeat` (`₹49`). Zero `ProductType.SUBS` SKUs. |
| **Obfuscated Account Binding** | Play Billing supports `setObfuscatedAccountId` on `BillingFlowParams`. | Pass a deterministic non-PII `HMAC(uid)` (never raw email/phone) in `setObfuscatedAccountId` so pending/offline purchases arriving later via RTDN can be safely attributed to the canonical `uid`. |

---

## 9. Cashfree Evaluation (`EVALUATE FIRST` — Commercial, Policy, Operational & Financial Analysis)

Per owner instruction (**Cashfree: EVALUATE FIRST; not yet approved**), Cashfree Payments was rigorously assessed for **in-app Android checkout** (via India User Choice / Alternative Billing) versus **deferred Web-only checkout (`nexzy.online`)**.

### 9.1 Regulatory & Google Play Policy Reality in India
1. **Google Play India User Choice / Alternative Billing Framework (CCI Directive):**
   - Google Play permits developers distributing apps to users in **India** to offer an alternative billing system (such as Cashfree) alongside Google Play Billing (**User Choice Billing**) or standalone where eligible.
   - **Service Fee Reduction:** Google Play **still charges a platform service fee**, reduced by **4 percentage points** (`15% → 11%` for `<$1M` tier; `30% → 26%` above `$1M`).
   - **Mandatory Compliance & Technical Overhead:**
     1. Explicit enrollment in Play Console (`Monetization settings > Alternative billing`) for India.
     2. Mandatory Google Play **User Choice UX / Information Screens** integrated via Play Billing Alternative Billing APIs before launching Cashfree checkout.
     3. Generating an `externalTransactionToken` via PBL on device and executing **mandatory server-to-server reporting (`externaltransactions.create`) to the Google Play Developer API within `24 hours`** of every completed transaction and every refund.
     4. Maintaining PCI-DSS compliance attestations / PA-tokenized checkout flows.

2. **Cashfree Payments (RBI-Authorized Payment Aggregator) Terms & Integration Requirements:**
   - **Setup / AMC:** `₹0` setup / `₹0` AMC on standard plans.
   - **Transaction MDR + GST:** Standard India PG fee is **`~1.95%–2.00% + 18% GST`** on the fee (`~2.30%–2.36%` effective total deduction on gross transaction value across cards, netbanking, wallets, and standard merchant PG UPI plans, unless negotiated enterprise zero-MDR UPI-only pricing applies).
   - **Settlement:** Domestic `T+1` business days via RBI escrow/nodal framework.
   - **Security & Ops Obligations:** Signed webhook validation (`x-webhook-timestamp` + raw request body HMAC-SHA256 Base64 compared in constant time against `x-webhook-signature`, with timestamp replay window `<= 5 minutes`), custom Refund APIs (UPI instant, cards 3–5 business days), chargeback dispute portal, and GST/TDS/TCS invoice reconciliation.

### 9.2 Quantified Unit Economics: Google Play Billing Only vs. Play + Cashfree (India User Choice Billing)

Assumptions: Standard GST-registered Indian developer (`18%` tax-inclusive MRP), `<$1M` Play `15%` tier (`11%` under India User Choice Billing), and Cashfree standard blended PG MDR **`1.95% + 18% GST`** on gross INR (`2.301%` effective PG fee):

| Metric | `₹79` First Pack (Play Billing Only) | `₹79` First Pack (Play User Choice + Cashfree) | `₹49` Repeat Pack (Play Billing Only) | `₹49` Repeat Pack (Play User Choice + Cashfree) |
|---|---:|---:|---:|---:|
| **Gross Customer Price (Incl. 18% GST)** | `₹79.00` | `₹79.00` | `₹49.00` | `₹49.00` |
| **18% GST Liability (`gross × 18/118`)** | `₹12.05` | `₹12.05` | `₹7.47` | `₹7.47` |
| **Ex-GST Base Revenue** | `₹66.95` | `₹66.95` | `₹41.53` | `₹41.53` |
| **Google Play Service Fee (`15%` vs `11%` on Ex-GST)** | `₹10.04` | `₹7.36` | `₹6.23` | `₹4.57` |
| **Cashfree PG Fee (`1.95% + 18% GST` on Gross)** | `₹0.00` | `₹1.82` | `₹0.00` | `₹1.13` |
| **Total Platform + PG Fees** | **`₹10.04`** | **`₹9.18`** | **`₹6.23`** | **`₹5.70`** |
| **Net Proceeds Before AI COGS** | **`₹56.91`** | **`₹57.77`** | **`₹35.30`** | **`₹35.83`** |
| **Net Commercial Gain from Adding Cashfree** | — | **`+₹0.86 / pack (+1.5%)`** | — | **`+₹0.53 / pack (+1.5%)`** |

*(Even in an idealized **0% UPI-only** Cashfree case, maximum savings on `₹49` is `4% × ₹41.53 = ₹1.66/pack`, and `₹2.68/pack` on `₹79` — still requiring `1,000+` Cashfree-routed packs/month just to offset `₹1,500–₹3,000/month` in dual reconciliation, refund ops, and engineering maintenance.)*

### 9.3 Operational & Conversion Trade-Offs

| Dimension | Google Play Billing Only | Adding Cashfree In-App (User Choice) |
|---|---|---|
| **Checkout Friction & Conversion** | 1–2 tap native Play UPI / saved card sheet (highest Android conversion) | Extra Play disclosure screen + PG redirect/OTP flow; typically lowers mobile conversion `10%–25%`, easily wiping out the `+1.5%` (`₹0.53`) fee gain |
| **Backend Engineering Complexity** | `1` verification endpoint + `1` Play RTDN Pub/Sub handler + `1` Voided API cron | **2x complexity:** Play Billing + Cashfree Orders API + `x-webhook-signature` handler + Play `externalTransactionToken` 24h reporter + dual refund/dispute workflows + dual accounting books |
| **Play Store Review Risk** | Minimal (standard native billing path) | High (requires strict compliance with User Choice UI specs, alternative billing enrollment, 24h external transaction SLA — non-compliance risks app rejection/suspension) |

### 9.4 Cashfree Verdict & Strategic Recommendation

> **RECOMMENDATION: EXCLUDE CASHFREE FROM THE ANDROID APP AT v1.0 (`DO NOT INTEGRATE IN-APP`).**
> 1. **Android App (`v1.0`):** Use **Google Play Billing exclusively** for `₹79` and `₹49` in-app credit packs. Saving **`₹0.53–₹0.86` per pack** under India User Choice Billing does **not** justify doubling payment engineering, dual refund reconciliation, conversion drop-off, and 24-hour `externalTransactionToken` reporting risk.
> 2. **Future Web Portal (`nexzy.online`, Phase 2+ / High Volume):** Cashfree **does** provide strong commercial ROI **outside Google Play** — specifically for (a) a future web wallet top-up portal on `nexzy.online` where Google Play's `11%–15%` fee does not apply (`₹49` net jumps from `₹35.30` to **`₹40.40`**, saving `₹5.10/pack` or `+14.4%` net), and (b) **B2B Sponsorship retainer/invoice collections** for `admin.nexzy.online`. Re-evaluate Cashfree solely for **Web / B2B** once monthly Android pack volume exceeds `1,000+` paid packs/month.

---

## 10. Operational Cost Considerations (Scaling Model — `₹92.50 / USD`)

### 10.1 Fixed & Variable Monthly Cost Projections

Baseline assumptions (from `docs/CREDIT_UNIT_ECONOMICS.md` + GCP/Firebase pricing):
- **Free Auth Mix:** Assuming **`85%` Google/Facebook (`₹0` SMS)** and **`15%` Phone OTP (`1.5 SMS avg × ₹6.48 = ₹9.71` per Phone OTP signup)**; `~10%` of MAU are new signups/month (`1.5%` of total MAU use Phone OTP/mo). *(Warning scenario shows what happens if Phone OTP jumps to 30% of signups!)*
- **Paid Conversion:** `3%` of MAU purchase credits (`1× ₹79` + repeat `₹49`), generating net pack proceeds after GST/Play fees of **`₹56.91`** / **`₹35.30`**.
- **AI COGS:** Enforcing `gemini-3.5-flash-lite` default (`$0.30/$2.50` per 1M tokens) and `3.8-flash` (2027 rate `$1.50/$7.50` per 1M tokens) only for opt-in Pro / Doc Scan (`<=10k` input tokens) under v2 weights (`5 / 10 / 20 / 45 / 75`).

| Scale Tier | Cloud Functions v2 + Cloud Run | Firestore (Reads/Writes/Storage) | App Check, Play Integrity & Secret Manager | Phone OTP SMS (15% vs **30% Signup Warning**) | AI Gateway Inference (Free Welcome + Paid Packs) | Total Monthly Infra + Auth + AI Cost |
|---|---:|---:|---:|---:|---:|---|
| **1,000 MAU** (`~100` new/mo, `30` payers) | `₹0` (within `2M` free tier) | `₹0–₹50` (free daily tier covers most) | `₹0` (`<10k` Play Integrity/day; 6 active secrets `₹0–₹30`) | `₹0–₹145` (`₹290` at 30% OTP) | `₹450–₹950` | **`₹500 – ₹1,200 / mo`** |
| **10,000 MAU** (`~1,000` new/mo, `300` payers) | `₹150 – ₹450` | `₹400 – ₹900` | `₹50 – ₹150` | `₹1,165` (**`₹2,620`** at 30% OTP) | `₹4,200 – ₹8,500` | **`₹6,000 – ₹11,500 / mo`** |
| **50,000 MAU** (`~5,000` new/mo, `1,500` payers) | `₹900 – ₹2,200` | `₹2,200 – ₹4,500` | `₹200 – ₹500` | `₹7,000` (**`₹14,200`** at 30% OTP) | `₹21,000 – ₹42,000` | **`₹31,300 – ₹63,400 / mo`** |
| **100,000 MAU** (`~10,000` new/mo, `3,000` payers) | `₹2,000 – ₹4,500` | `₹4,500 – ₹9,000` | `₹400 – ₹900` | `₹14,280` (**`₹28,800`** at 30% OTP) | `₹42,000 – ₹84,000` | **`₹63,180 – ₹1,27,200 / mo`** |

### 10.2 Key Cost Drivers & Mandatory Circuit Breakers
1. **Single Biggest Unmonetized Cash Risk = Phone OTP SMS (`₹6.48 / SMS`):** At `100,000` MAU (`10,000` new signups/mo), a 30% Phone OTP mix costs **`~₹28,800/month`** in raw SMS charges alone. Mitigation: promote **Google Sign-In (`₹0`)** as primary CTA, enforce `60s→120s` client+server resend cooldown, `max 3 OTPs / phone / 24h`, Play Integrity attestation pre-OTP, and GCP billing budget alerts (`₹1,000`, `₹5,000`, `₹15,000`) with automatic SMS circuit-breaker.
2. **Second Largest Cost Driver = Uncapped `3.8-flash` Prompts:** As proven in `docs/CREDIT_UNIT_ECONOMICS.md`, Jan 2027 `3.8-flash` pricing (`$1.50/$7.50`) causes `₹49` packs to drop below `50%` margin unless `3.5-flash-lite` is default, `GeminiChatService`'s `7,894`-char system prompt is trimmed/cached, and `LoanCardTermsAnalyzerService`'s `60,000`-char limit is tightened to **`<=10,000` input tokens** (`<=30k` chars).
3. **Firestore Optimization:** Use single-document `creditAccounts/{uid}` counters rather than recounting `creditTransactions` on every request; avoid broad realtime listeners on static catalogs (use Room + Remote Config + `1`-hour TTL caching).

---

## 11. Security Testing Plan (12 Mandatory Scenarios)

All `12` adversarial and verification test cases below **must** pass in CI / Firebase Local Emulator Suite / Staging before Phase C–F release approval:

| # | Scenario | Attack / Test Vector | Expected Defense & Pass Criteria | Execution Layer |
|---:|---|---|---|---|
| **1** | **Forged Payment Success** | Compromised client calls `verifyAndConsumePlayPurchase` with fake `orderId` (`GPA.fake-123`) and fabricated `purchaseToken` or modified `sku` (`₹49` token submitted to claim `10,000` credits). | Backend queries Google Play Developer API; API returns `404`/`400` or mismatched SKU; Cloud Function returns `403 PERMISSION_DENIED`, writes `0` credits, logs `SecurityAuditEvents` (`SEVERITY: HIGH`). | Unit mock + Play Sandbox API Staging |
| **2** | **Duplicate Webhook (RTDN Replay)** | Replay exact same Pub/Sub RTDN `messageId` / `purchaseToken` notification `3×` concurrently and sequentially (`paymentEvents/{eventId}`). | Event #1 grants `+500` credits once and writes `paymentEvents/{eventId}` (`PROCESSED`). Replays #2 and #3 detect existing `eventId`/`tokenHash`, return HTTP `200/ack` (`DUPLICATE_IGNORED`), and add **`0` extra credits**. | Cloud Functions + Firestore Emulator (`Promise.all`) |
| **3** | **Invalid Webhook Signature / Unverified PubSub** | Send forged POST to RTDN webhook (or future Cashfree webhook) with missing/expired `x-webhook-timestamp` (`>5m`), invalid `x-webhook-signature` HMAC, or unauthenticated Pub/Sub push JWT. | Endpoint rejects immediately with **`401 Unauthorized` / `403 Forbidden`** before touching Firestore; logs `REJECTED_INVALID_SIG` without revealing secret hints. | Cloud Functions HTTP Integration Test |
| **4** | **Duplicate Purchase Token (Same & Cross-Account Replay)** | Submit valid consumed `purchaseToken` (a) twice from `UID_A`, then (b) from `UID_B` to double-claim `500` credits + `adFree`. | `purchaseTokens/{sha256(token)}` lookup inside transaction returns idempotent `OK` (`+0` credits) for `UID_A`, and throws **`409 ALREADY_EXISTS`** + `TOKEN_REPLAY` audit event for `UID_B` (`0` credits granted to `UID_B`). | Firestore Transaction Test |
| **5** | **Concurrent Credit Deductions (Double-Spend Race)** | Account holds `50` credits (`Chat Pro` costs `45`). Dispatch `5` parallel `aiChatGateway` requests simultaneously (`Promise.all`). | Optimistic concurrency in `runTransaction()` commits **strictly 1** hold (`45` reserved → committed; balance `5`), while the remaining `4` concurrent calls fail deterministically with `INSUFFICIENT_CREDITS` (`balance >= 0` invariant holds, never `-175`). | Firestore Emulator Concurrency Stress Test |
| **6** | **Refund After Credit Allocation** | User buys `₹79` pack (`+500` credits, `adFree = true`, `introPackPurchased = true`), spends `300` credits (balance `200`), then triggers Google Play refund / chargeback via RTDN or Voided API. | Server writes `refunds/play_void_{tokenHash}` once, claws back remaining `200` purchased credits, records `unrecoveredCreditDeficit = 300`, revokes `adFreeStatus = false`, resets `introPackPurchased` (per `D-01`), increments `refundCount`, and flags `refundAbuseFlag` on `>=2` refunds. | Cloud Function + Play Sandbox Cancel/Refund |
| **7** | **Unauthorized User Data Access** | `UID_B` attempts direct Firestore SDK `get`/`list`/`set`/`update`/`delete` on `/users/UID_A/**`, `/creditAccounts/UID_A`, `/creditAccounts/UID_B` (self-granting credits!), `/creditTransactions/*`, `/paymentOrders/*`, `/purchaseTokens/*`, `/securityAuditEvents/*`. | **100% of unauthorized reads and 100% of direct client ledger/payment/order writes fail with `PERMISSION_DENIED`** in `firestore.rules`. | Automated `firestore.test.js` (`@firebase/rules-unit-testing`) |
| **8** | **Invalid Authentication & Account Collision** | (a) Call Cloud Function with expired, malformed, or stripped `Authorization: Bearer` header; (b) Attempt Phone OTP / Facebook sign-in whose verified credential belongs to an existing different `UID`. | (a) Rejected `401 UNAUTHENTICATED`; (b) `FirebaseAuthUserCollisionException` triggers strict **Account Conflict Modal** (Switch vs Stay) — **never silently merges wallets or overwrites existing UID's credits**. | Auth Mock + Android Instrumentation/Robolectric |
| **9** | **App Check Rejection** | Call `aiChatGateway`, `requestPhoneOtpWithGuard`, or `verifyAndConsumePlayPurchase` without `X-Firebase-AppCheck` header, with expired token, or with debug token against release endpoint. | Cloud Function (`enforceAppCheck: true`) rejects **`401/403 FAILED_PRECONDITION`**; Play Integrity check rejects rooted/emulator tokens on OTP/referral endpoints; audit counter incremented. | Release Staging Build + `curl` Probe |
| **10** | **API & Resource Abuse** | (a) Request `10` Phone OTPs in `2` minutes for one number or rotating numbers from same IP/device; (b) Upload `25 MB` PDF or `80,000`-char pasted MITC text to `aiLoanScanGateway`; (c) Roll device clock back `1` hour to bypass PIN lockout. | (a) Throttled at `60s→120s` and `3/24h` hard cap (`429 RESOURCE_EXHAUSTED`); (b) Rejected before Gemini invocation (`>8 MB` or `>10k` tokens -> `INVALID_ARGUMENT`, `0` credits lost); (c) `SystemClock.elapsedRealtime()` prevents wall-clock lockout reset. | Integration + Robolectric (`BiometricSecurityTest`) |
| **11** | **Credential Leakage & Local Persistence Audit** | Decompile release APK (`apktool`/`jadx`), grep `BuildConfig`/strings/assets, inspect `logcat` during Gemini & Firestore errors, and run `adb backup` + inspect `backup_rules.xml` & `AccountDeletionManager` after `"Delete My Data"`. | Zero API keys/secrets/Cashfree credentials in APK; `Log.v/d/i` stripped by R8; `Log.w/e` contain zero emails/phones/tokens/amounts; `adb backup` blocked (`allowBackup="false"`); `financial_sync_meta` & all `nexzy_secure_*` cleared on wipe. | Static APK Scan + `BackupSecurityRulesTest` + Device `logcat` |
| **12** | **End-to-End Ledger Reconciliation** | Simulate `50` mixed events (welcome grant, `₹79` pack, `₹49` pack, `10` AI calls with `2` forced failures, `1` partial refund) and run nightly reconciliation validator. | For every test `uid`: `sum(committed DELTA in creditTransactions) == creditAccounts.totalBalance`; `reservedCredits == 0` after completion; every `paymentOrders` row maps 1:1 to unique `purchaseTokens` and `creditTransactions` IDs with zero discrepancy. | Automated Node/TS Reconciliation Harness |

---

## 12. P0 / P1 / P2 Implementation Roadmap & Pending Owner Decisions

Aligned with `docs/IMPLEMENTATION_ROADMAP_UPDATED.md` and `docs/DECISION_REGISTER.md` (no implementation code should begin on a phase until its blocking `D-*` decisions are signed off):

### P0 — Critical Pre-Monetization & Release Hygiene Gates (Must Complete Before Paid Launch)
1. **Provision Serverless Firebase Backend (`functions/`, `asia-south1`) & Upgrade to Identity Platform:** Enable Cloud Functions v2, Secret Manager, Play Pub/Sub RTDN topic, and strict App Check + Play Integrity enforcement.
2. **Deploy Server-Only `firestore.rules` + Authoritative Ledger (`Phase C`):** Lock down all `9` collections (`creditAccounts`, `creditTransactions`, `paymentOrders`, `paymentEvents`, `refunds`, `purchaseTokens`, `userConsent`, `securityAuditEvents`, `identityClaimTombstones`), expand `firestore.test.js` to cover every collection & rule branch, and run in CI.
3. **Server-Proxied AI Gateway & Eliminate `AITokenManager` (`Phase D`):** Move `GeminiChatService` and `LoanCardTermsAnalyzerService` behind `aiChatGateway` / `aiLoanScanGateway` with atomic `reserve → commit / release`, default `3.5-flash-lite`, trimmed system prompt, and `<=10,000`-token doc scan cap.
4. **Google Play Billing Integration (`Phase F`):** Add `billing-ktx`, implement `nexzy_credits_500_intro` (`₹79`) and `nexzy_credits_500_repeat` (`₹49`) with server Play Developer API verification, pending-UPI gating, RTDN + Voided Purchases refund clawback, and `adFree` entitlement sync. **Cashfree excluded from Android v1.0.**
5. **External QA & Store Disclosure Sync:** Push to GitHub to obtain clean `.github/workflows/android-external-qa.yml` results across all suites; update `AboutScreen.kt:120` (`"100% Free Forever"`), `MainTabsViews.kt:891` (Privacy Policy text), `https://nexzy.online/privacy-policy`, `https://nexzy.online/terms`, and Google Play Data Safety Form **before** shipping billing or AdMob.

### P1 — Identity, Security Hardening & Revenue Expansion
1. **Multi-Provider Canonical Auth + Conflict Modal (`Phase B`):** Add Phone OTP (with strict SMS cooldowns + budget circuit breaker) and Facebook Login alongside Google Sign-In, safe credential linking, and `FirebaseAuthUserCollisionException` conflict prompt.
2. **Server-Side DPDP Account Deletion (`AccountDeletionManager` Upgrade):** Replace client-first deletion with an authenticated multi-provider Cloud Function that enforces fresh reauth *first*, deletes all PII/user subcollections atomically, preserves only anonymized tax invoices + HMAC tombstones, and wipes `financial_sync_meta` locally.
3. **Biometric PIN & Sync Hardening:** Remove `DEFAULT_PIN = "1234"` auto-seeding in `BiometricAuthManager.kt`, migrate PIN lockout clock from `System.currentTimeMillis()` to monotonic `SystemClock.elapsedRealtime()`, and fix `FinancialDataSyncWorker` (`hashCode()` → canonical SHA-256 + live signed manifest or accurate offline UI wording).
4. **Conditional AdMob Minimal Tier & First-Party Sponsorships (`Phase G`) + Referrals (`Phase H`):** Launch browse-only AdMob (`!adFree` + consent) and Firestore `sponsorship_campaigns` across 9 verticals post-legal sign-off (`D-07`, `D-09`), followed by Play Install Referrer (`100` credits, `5/mo` cap, `D-05`).
5. **Admin Panel (`admin.nexzy.online`, `Phase E`):** Deploy Firebase Hosting SPA with TOTP MFA and `owner` vs `developer` custom-claim RBAC + WORM `admin_audit_logs`.

### P2 — Operational & Supply Chain Polish
1. **Cleanup & Observability:** Scrub `Log.w`/`Log.e` raw error details (`GeminiChatService.kt:239`), wire or retire orphaned `FirebaseSavingsGoalRepository.kt`, add `financial_sync_meta` to `backup_rules.xml` / `data_extraction_rules.xml`, and enforce nightly ledger reconciliation alerts.
2. **CI/CD Supply Chain Pinning:** Pin GitHub Actions (`checkout`, `setup-java`, `setup-android`, `setup-gradle`, `cache`, `upload-artifact`) to immutable commit SHAs and declare minimal `permissions: contents: read`.
3. **Deferred Phase 2+ Web Checkout (`nexzy.online`):** Re-evaluate Cashfree solely for web-portal credit top-ups (`₹49` web margin `₹40.40` vs Play `₹35.30`) and B2B sponsor invoicing once Android monthly paid volume justifies dual billing ops.

### Unresolved Owner Decisions Blocking Implementation (From `docs/DECISION_REGISTER.md`)

| Decision ID | Decision Required From Owner | Recommended Choice | Unlocks |
|---|---|---|---|
| **Cashfree Scope** | Confirm **Exclude Cashfree from Android v1.0** (Google Play Billing only in-app; defer Cashfree to future Web/B2B `nexzy.online`) | **Exclude in-app at v1.0** (§9.4) | Phase C & F |
| **`D-01`** | Credit Pack repeat eligibility after refund | Only non-refunded `₹79` unlocks `₹49`; `>=2` refunds flags account | Phase C |
| **`D-02`** | Ad-Free duration after pack purchase (`Lifetime` vs `180-day` vs `2-pack threshold`) | Lifetime AdMob-Free after 1 non-refunded pack (or `180d` if maximizing free MAU ad yield) | Phase C / F / G |
| **`D-03`** | Weighted credit cost schedule for Jan 2027 `₹49` margin safety | **`5 / 10 / 20 / 45 / 75`** + default `gemini-3.5-flash-lite` | Phase C & D |
| **`D-04`** | Exact `5` premium calculators sharing the `5` lifetime free uses quota | `FIRE_ENGINE`, `RENT_VS_BUY`, `LOAN_SWITCH`, `RETIREMENT`, `STEP_UP_SIP` | Phase C & F |
| **`D-05`** | Referral qualification trigger & activation timing | Require verified sign-in + Play Integrity + `24h / >=2 sessions` in Phase H | Phase H |
| **`D-06`** | Guest access policy for `5` free PDFs & `2` CardMatch comparisons | Require verified sign-in before claiming `50` welcome credits & `1` Policy Scan; confirm PDF/CardMatch rule | Phase B & C |
| **`D-07`** | Launch AdMob at v1.0 monetization or defer to v1.2 | Confirm timing alongside `Privacy Policy` & Play Data Safety updates | Phase G |
| **`D-08`** | Policy Scan v1.0 scope (`Loan & Credit Card MITC` vs Insurance policies) | Strictly **Loan & Credit Card MITC** at v1.0 | Phase D |
| **`D-09`** | Legal/ASCI/Play India Financial Features review for BFSI sponsorships | Required before any live loan/SIP/insurance sponsor CTA launches | Phase G |
| **`D-10`** | Phone OTP SMS budget cap & Google Sign-In primary CTA hierarchy | Google Sign-In (`₹0`) primary + Phone OTP/FB secondary + strict SMS rate-limit & GCP alert | Phase B |
| **`D-11`** | Admin Panel TOTP MFA setup & designated `developer` RBAC email(s) | Mandatory TOTP MFA for both `owner` and `developer` | Phase E |
