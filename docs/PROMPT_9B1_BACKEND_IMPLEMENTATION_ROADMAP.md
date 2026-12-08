# NexzyMoney — Prompt 9B.1: Secure Firebase Backend Implementation Roadmap

**Document Date:** December 6, 2026  
**Prerequisite Review:** `docs/PROMPT_9B1_BACKEND_ARCHITECTURE_REVIEW.md`  
**Mode:** **Planning & Sequencing Only** (Zero implementation code, rules, or Firebase changes performed).  
**Target Environment:** `nexzymoney-staging` (new staging project) → `gen-lang-client-0264727022` (production, named DB `ai-studio-android-nexzymon-0922ad1f-b092-445b-8157-e095bea88ad9`, region `asia-south1`).

---

## 1. End-to-End Implementation Phases & Dependencies

```text
[Gate 0: Owner Decisions + Blaze/Staging Setup]
        │
        ▼
[Phase 1A: Firebase Workspace, Named DB & Rules Foundation]
        │
        ├──► [Phase 1B: Core Credit Ledger, Holds, Welcome Tombstones & Checkpoints]
        │            │
        │            ▼
        ├──► [Phase 1C: DPDP Account Deletion, Consent & Scheduled Reapers]
        │            │
        │            ▼
        └──► [Phase 1D: 15-Scenario Emulator Security Suite & Load Verification]
                     │
                     ▼  (Phase 1 Backend Foundation Signed Off)
     ┌───────────────┴────────────────┐
     ▼                                ▼
[Phase 2A: Play Billing + RTDN]   [Phase 2B: Server AI Gateway]
     │                                │
     └───────────────┬────────────────┘
                     ▼
[Phase 2C: Android Client Integration & AITokenManager Migration]
```

---

## 2. Detailed Phase Breakdown

### Gate 0 — Owner Approvals & GCP/Firebase Prerequisites (Blocking Start)
- **Owner Actions Required (see `docs/PROMPT_9B1_OWNER_DECISIONS.md`):**
  - Approve Blaze billing & GCP budget alerts (`₹500 / ₹2,000 / ₹5,000`).
  - Authorize creation of `nexzymoney-staging` project (`asia-south1`).
  - Provide Google Play Console App Signing **SHA-256** fingerprint for App Check Play Integrity registration.
  - Sign off on `D-01` (refund repeat pack rule), `D-02` (ad-free duration), `D-03` (weighted credit schedule `5/10/20/45/75`), `D-04` (exact `5` premium calculators), and `D-06` (guest access boundaries).

### Phase 1A — Backend Workspace, Named DB Lock & Security Rules Foundation
- **Deliverables:**
  1. Update `firebase.json` with `"functions": [{ "source": "functions", "codebase": "default" }]`, `"firestore"` rules/indexes, and emulator ports (`auth:9099`, `firestore:8085`, `functions:5001`, `pubsub:8086`).
  2. Add `.firebaserc` with explicit `staging` and `prod` aliases (no accidental deploy to prod).
  3. Initialize `functions/` (`Node 22`, `TypeScript strict`, `firebase-functions@^6`, `firebase-admin@^13`, `zod`, ESLint).
  4. Implement `functions/src/config/firebase.ts` enforcing named DB ID `ai-studio-android-nexzymon-0922ad1f-b092-445b-8157-e095bea88ad9` (fail-fast if missing or `(default)`), plus dedicated least-privilege IAM SA bindings (`nexzy-wallet-sa`, `nexzy-billing-sa`).
  5. Upgrade `firestore.rules` & create `firestore.indexes.json`:
     - Preserve `/users/{uid}/savingsGoals`, `/currencyConversions`, `/reminders` (`100%` backward-compatible).
     - Restrict `/users/{uid}` client updates via `hasOnly(['email', 'displayName', 'preferredLanguage', 'createdAt', 'updatedAt'])`.
     - Lock `creditAccounts`, `creditHolds`, `creditTransactions`, `ledgerCheckpoints`, `accountHashes`, `paymentOrders`, `purchaseTokens`, `paymentEvents`, `refunds`, `userConsent`, `securityAuditEvents`, and `identityClaimTombstones` as **server-write-only** (`read: if false` on internal tables).
     - Add explicit catch-all `match /{document=**} { allow read, write: if false; }`.
- **Exit Gate:** `firestore.test.js` passes all unauthorized-write, IDOR, and legacy compatibility checks locally in Emulator.

### Phase 1B — Core Ledger Engine, `creditHolds`, Checkpoints & Welcome Tombstones
- **Dependencies:** Phase 1A + Owner sign-off on `D-03`, `D-04`, `D-06`.
- **Deliverables:**
  1. **Secret Manager Setup:** Create `TOMBSTONE_HMAC_PEPPER_V1` & `ACCOUNT_HASH_PEPPER_V1`.
  2. **`bucketAllocator.ts` & `creditAccountRepo.ts`:**
     - Deterministic debit order (`promotional -> welcome -> referral -> purchased`) + invariants (`totalBalance == sum(buckets)`, `availableBalance == totalBalance - reservedCredits >= 0`).
     - Server-only `reserveCreditHold` / `commitCreditHold` / `releaseCreditHold` (for future AI Gateway; **no client `RELEASE` endpoint**).
     - Single-step atomic `consumeFeatureOrCredits` callable (`PDF_EXPORT`, `PREM_CALC`, `CARD_COMPARE`) with `unlockedCardSets/{sigHash}` idempotency.
  3. **`welcomeGrant.ts` & `bootstrapAndClaimWelcome`:**
     - Normalizes verified identifiers (`email_verified == true` with Gmail dot-folding, verified E.164 phone, Facebook ID, Play Integrity device hash).
     - Versioned HMAC lookup (`v1:em:<hmac>`, supporting future `pepperVersion` dual-read rotation).
     - Grants `50` welcome credits **once**, seeds `accountHashes/{hmacUid}`, and logs `WELCOME_GRANT` or `WELCOME_DENIED_TOMBSTONE`.
  4. **`getWalletSummary` Callable:** Returns authoritative `WalletSnapshotDto`, eligible pack SKU (`₹79` vs `₹49`), and recent ledger rows.
- **Exit Gate:** `ledgerConcurrency.test.ts`, `idempotency.test.ts`, and `welcomeTombstone.test.ts` pass `100%`.

### Phase 1C — DPDP Deletion, Consent Service & Scheduled Recovery/Reconciliation
- **Dependencies:** Phase 1B.
- **Deliverables:**
  1. **`consentService.ts` & `recordUserConsent`:** Server-stamped DPDP & Play policy consent persistence in `userConsent/{uid}`.
  2. **`accountDeletion.ts` & `deleteUserAccountData`:**
     - Pre-flight `auth_time <= 300s` check before touching any document.
     - Writes/updates versioned `identityClaimTombstones` first.
     - Deletes PII (`/users/{uid}/**`, `creditAccounts/{uid}`, `unlockedCardSets`, `accountHashes/{hmacUid}`).
     - Anonymizes `paymentOrders`, `creditTransactions` (paid accounts), `refunds`, and `userConsent` under `DEL_${uidHash}`.
     - Emits `ACCOUNT_DELETED` audit event (zero PII in Cloud Logging) and calls `admin.auth().deleteUser(uid)` last.
  3. **Scheduled Jobs:**
     - `reapExpiredCreditHolds` (every `10 min` via Cloud Scheduler): expires `ACTIVE` holds `> 5 min` old, restoring `availableBalance`.
     - `reconcileCreditLedgers` (daily `02:30 IST`): checks deltas since `ledgerCheckpoints/{uid}.lastTxCreatedAt`, updates checkpoint, and fires `CRITICAL` `LEDGER_MISMATCH` alert on drift.
- **Exit Gate:** `deletionRetention.test.ts` + Reaper + Checkpoint Reconciliation tests pass `100%`.

### Phase 1D — Staging Verification, CI Integration & Load Audit
- **Dependencies:** Phase 1C + `nexzymoney-staging` project + CI GitHub workflow update.
- **Deliverables:**
  1. Add `firebase-emulator-qa.yml` (or job in CI) running `node --test firestore.test.js`, `functions` unit/integration tests, TypeScript check, ESLint, and secret-grep check on every PR.
  2. Deploy Phase 1 backend to **`nexzymoney-staging`**.
  3. Verify App Check (`Debug` + Staging Play Integrity), Cloud Monitoring alerts, and `k6` concurrency load test (`50 RPS`, `< 400ms` P95).
- **Exit Gate:** All 15 security scenarios from `PROMPT_9B1_BACKEND_ARCHITECTURE_REVIEW.md §10` verified green on Emulator + Staging.

---

### Post-Foundation Monetization & Client Integration Phases (Built Upon Phase 1)

| Phase | Scope | Key Guardrails |
|---|---|---|
| **Phase 2A — Play Billing & RTDN (`Phase C` Ready)** | Implement `verifyAndConsumePlayPurchase`, `handlePlayRtdn` (`onMessagePublished` Pub/Sub trigger resolving `uid` via `accountHashes`), `reconcileVoidedPurchases`, Play Developer API verification (`purchaseState == 0`, `consuming`), and refund clawbacks. | Zero client-trusted callbacks; `PENDING` UPI stays pending until Play settles; Cashfree excluded. |
| **Phase 2B — Server AI Gateway (`Phase D` Ready)** | Implement `aiChatGateway` & `aiLoanScanGateway` executing `reserve → Vertex AI/Gemini → commit / auto-release` purely server-side; default `gemini-3.5-flash-lite`, `<= 10k` input token doc scan cap, `usageMetadata` telemetry. | Client never sees `RESERVE`/`RELEASE` mechanics; `0` credits lost on Gemini errors or non-loan rejections. |
| **Phase 2C — Android Client Integration (`Phase F`)** | Add `firebase-functions` & `billing-ktx` to Android; wire `NexzyBackendRepository`; update `AccountDeletionManager` (`deleteUserAccountData` + `financial_sync_meta` local wipe); retire `AITokenManager`; update `AboutScreen.kt:120` & `MainTabsViews.kt:891` + Privacy Policy PITR/deletion SLA; restrict `/users/{uid}` `delete` rule once active client version adopts backend deletion. | Preserve all `45` calculators, `6` categories, `4` tabs, Room v7 offline support, and Google Sign-In. |

---

## 3. Migration & Rollback Plan

### 3.1 Existing Data & Client Migration Strategy
1. **Zero Breaking Changes During Phase 1 Deploy:**
   - Existing Android v1.0 clients only touch `/users/{uid}/reminders` (via `ReminderRepository.kt`) and local Room `AppDatabase` v7 (`nexzymoney_offline.db`).
   - Phase 1 `firestore.rules` explicitly preserves `/users/{uid}/savingsGoals`, `/currencyConversions`, and `/reminders` (keeping `reminders.updatedAt` integer compatibility).
   - Keep `allow delete: if isOwner(userId)` on `/users/{uid}` temporarily **until** the Android release carrying `deleteUserAccountData` reaches forced/adopted minimum version (via Remote Config `min_supported_version`), then flip `/users/{uid}` `allow delete: if false`.
2. **Migrating From Local `AITokenManager` (`3/day`) to Server Credits (`50` Welcome):**
   - No local token transfer is needed because `nexzy_ai_token_prefs` only tracked ephemeral daily free resets (`3/day`).
   - On first authenticated launch after the Phase 2C app update, Android invokes `bootstrapAndClaimWelcome` (issuing `50` server welcome credits + fresh lifetime free quotas `5/5/1/2`) and clears `nexzy_ai_token_prefs`.
3. **Migrating Room Goals & History:**
   - Room v7 stays local source of truth; no schema migration (`v7 -> v8`) is required.

### 3.2 Instant Rollback Procedures (< 5 Minutes)

| Failure Scenario | Trigger Condition | Exact Rollback Action | Data & Financial Safety |
|---|---|---|---|
| **1. Firestore Rules Break Legacy Sync** | Clients report `PERMISSION_DENIED` on `/users/{uid}` or `reminders`. | `firebase deploy --only firestore:rules -P prod` from previous tagged commit. | Zero data modified; rules deploy is atomic in seconds. |
| **2. Cloud Function Logic / 5xx Regression** | Error rate `> 2%` or bad ledger calc in newly deployed revision. | Shift Cloud Run traffic `100% -> previous healthy revision` via `gcloud run services update-traffic` (or redeploy prior Git tag); toggle Remote Config `backend_monetization_enabled = false` kill switch. | In-flight holds auto-expire in `<= 5 min` via `reapExpiredCreditHolds`; idempotency keys block duplicates. |
| **3. App Check Play Integrity Key Mismatch** | Valid Play Store release APK users receive `401/403 FAILED_PRECONDITION`. | Add missing Play App Signing SHA-256 in Firebase Console App Check immediately; if emergency mitigation needed during propagation, temporarily set Callable App Check to monitor/unenforced while **keeping Firebase Auth + Play API verification strictly active**. | Auth + Firestore server-only write locks remain 100% intact. |
| **4. Play Billing / RTDN Misattribution** | Pending UPI purchases not crediting or double-refund alert fires. | Disable `credit_store_enabled` via Remote Config kill switch in `< 60s`; pause `handlePlayRtdn` Pub/Sub trigger while inspecting `paymentEvents` & `securityAuditEvents`; replay safely via idempotent `eventId`. | `purchaseTokens/{tokenHash}` lock prevents any double credit grant during replay. |
