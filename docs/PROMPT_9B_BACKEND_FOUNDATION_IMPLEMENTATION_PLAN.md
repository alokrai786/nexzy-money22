# NexzyMoney — Prompt 9B: Secure Firebase Backend Foundation Implementation Plan (Phase 1)

**Document Date:** December 6, 2026  
**Target Platform:** Firebase (`project_id = "gen-lang-client-0264727022"`, `project_number = "537438717147"`) + Android App (`com.aistudio.nexzymoney.vpxqra`)  
**Prerequisite Audit:** `docs/PROMPT_9A_SECURITY_REVENUE_ARCHITECTURE_AUDIT.md`  
**Plan Scope:** **Phase 1 — Secure Firebase Backend Foundation** (Planning document only; zero modifications made to application code, Gradle, Room, Firestore rules, or live Firebase resources).  
**Preserved Owner Baselines:**
- Retain **Firebase** (`asia-south1`) as sole backend platform; retain **Room (`AppDatabase` v7)** for offline/local calculations.
- **Exclude Cashfree** from Android v1.0; use **Google Play Billing** for Android digital credit purchases.
- **SKUs & Pricing:** `50` one-time welcome credits; first `500`-credit pack **`₹79`**; subsequent `500`-credit packs **`₹49`**; **zero subscriptions**.
- Preserve all `45` existing calculator formulas, existing Google Sign-In, savings goals, and reminders without data loss.

---

## 1. Existing Firebase & Persistence Architecture Findings

Direct inspection of `firebase.json`, `firestore.rules`, `storage.rules`, `firestore.test.js`, `firebase-blueprint.json`, `app/google-services.json`, `firebase_applet_config.xml`, and `app/src/main/java/` establishes the current baseline:

| Layer | Verified Current State | Compatibility & Risk Notes for Phase 1 |
|---|---|---|
| **Firestore Named Database** | `firebase.json:3` and `firebase_applet_config.xml:3` configure a **named database**: `ai-studio-android-nexzymon-0922ad1f-b092-445b-8157-e095bea88ad9` (not `(default)`). | **CRITICAL:** All Cloud Functions (`firebase-admin`) and `firestore.rules` deployments **must explicitly target this named database ID**; calling bare `getFirestore()` would silently write to `(default)`. |
| **Cloud Functions** | **Absent.** `firebase.json` defines only `firestore` and `emulators` (`firestore:8085`, `auth:9099`); no `functions/` folder or `firebase-functions` Android SDK exists. | Phase 1 introduces `functions/` (Cloud Functions v2, TypeScript, Node 22, `asia-south1`) without disturbing existing client paths. |
| **Active Firestore Subcollections** | `firestore.rules` governs `/users/{userId}` plus `savingsGoals`, `currencyConversions` (`update: if false`), and `reminders`. | `ReminderRepository.kt:101-143` actively mirrors/deletes `/users/{uid}/reminders` using `updatedAt = System.currentTimeMillis()`. `FirebaseSavingsGoalRepository.kt` exists for `/users/{uid}/savingsGoals` but is not yet wired to UI. **Existing rules and field shapes for these paths must remain backward-compatible.** |
| **Room Local Database** | `AppDatabase.kt` (`version = 7`, `nexzymoney_offline.db`, `exportSchema = true`) with `9` entities: `CurrencyConversionEntity`, `SavingsGoalEntity`, `GoalContributionEntity`, `CachedExchangeRateEntity`, `SavedCalculationPlanEntity`, `FinancialRuleEntity`, `AIFeedbackEntity`, `ReminderEntity`, `HistoryEntryEntity`. | **Do not bump or alter Room v7 schema** in Phase 1. Keep offline calculators, history, saved plans, goals, and reminders fully functional without network dependency. |
| **Authentication** | `GoogleAuthManager.kt` implements Credential Manager Google Sign-In (`FirebaseAuth`, OAuth Android + Web clients in `app/google-services.json`). | **Keep Google Sign-In working as-is** in Phase 1 while building backend UID bootstrap, `auth_time` freshness checks, and future multi-provider reauth hooks. |
| **App Check** | `FirebaseAppCheckManager.kt` installs `PlayIntegrityAppCheckProviderFactory` (with `RecaptchaAppCheckProviderFactory` fallback) in release and isolated `DebugAppCheckProviderFactory` in `src/debug/`. | Client sends App Check tokens automatically; Phase 1 activates server enforcement (`enforceAppCheck: true`) on all new protected Callables. |
| **AI & Credits Gap** | `AITokenManager.kt` stores `3` daily + `3` share tokens in local `EncryptedSharedPreferences` (`nexzy_ai_token_prefs`). `GeminiChatService.kt` & `LoanCardTermsAnalyzerService.kt` call `Firebase.ai` directly from device. | Local `AITokenManager` stays untouched during Phase 1 backend stand-up, then transitions in Phase D/F once backend wallet + AI Gateway are verified. |
| **Account Deletion Gap** | `AccountDeletionManager.kt:366-416` deletes Firestore user docs **before** `user.delete()`, causing permanent data wipe if `RecentLoginRequired` triggers and user cancels reauth; omits `financial_sync_meta`. | Phase 1 adds server-orchestrated `deleteUserAccount` callable enforcing fresh `auth_time` *before* deleting cloud records and retaining only anonymized/HMAC tombstones. |
| **Firestore Rules Tests** | `firestore.test.js` (`91` lines, `4` `node:test` cases) checks unauth deny, Alice/Bob isolation, valid `savingsGoals` create, and negative `targetAmount` rejection. | Must be expanded in Phase 1 to test all new monetization/audit/consent collections, field-tampering denials, `reminders`, and Cloud Function emulator transactions. |

---

## 2. Proposed Backend Folder Structure

Add a dedicated `functions/` workspace at the repository root alongside updated `firebase.json` emulator and codebase configuration (no changes to Android `app/` source in Phase 1):

```text
nexzy-money22/
├── firebase.json                        # Add "functions" codebase + functions/pubsub emulators
├── firestore.rules                      # Preserve user subcollections + lock ledger/payment/audit collections
├── firestore.indexes.json               # Composite indexes for CreditTransactions, PaymentOrders, SecurityAuditEvents
├── firestore.test.js                    # Expanded Rules Emulator test suite (client-deny + owner-isolation)
└── functions/
    ├── package.json                     # Node 22, TypeScript 5.x, firebase-functions@^6, firebase-admin@^13, zod
    ├── tsconfig.json                    # Strict TypeScript (strict: true, noImplicitAny: true)
    ├── .eslintrc.cjs                    # Security & async/promise lint rules (no floating promises)
    ├── .env.example                     # Non-secret environment vars (FIRESTORE_DATABASE_ID, REGION=asia-south1)
    ├── src/
    │   ├── index.ts                     # Exports all Cloud Functions v2 entry points
    │   ├── config/
    │   │   ├── firebase.ts              # Initializes Admin SDK + getFirestore(FIRESTORE_DATABASE_ID) singleton
    │   │   ├── constants.ts             # Approved SKUs (₹79/₹49, 500 credits), 50 welcome credits, free allowances
    │   │   └── secrets.ts               # defineSecret(...) declarations (TOMBSTONE_HMAC_PEPPER, PLAY_SERVICE_ACCOUNT)
    │   ├── middleware/
    │   │   ├── authGuard.ts             # Validates context.auth, uid, token claims, recent auth_time (<= 5 min)
    │   │   ├── appCheckGuard.ts         # Enforce App Check + structured SecurityAuditEvent logging on anomaly
    │   │   └── validation.ts            # Zod schemas for every callable payload & idempotencyKey format
    │   ├── domain/
    │   │   ├── ledger/
    │   │   │   ├── creditAccountRepo.ts # Initialize CreditAccounts + atomic reserve/commit/release/grant helpers
    │   │   │   ├── bucketAllocator.ts   # Deterministic debit order: promotional -> welcome -> referral -> purchased
    │   │   │   └── reconciliation.ts    # Invariant verification: sum(COMMITTED tx) == totalBalance
    │   │   ├── identity/
    │   │   │   ├── welcomeGrant.ts      # HMAC tombstone check + atomic 50 welcome credits grant (once per person)
    │   │   │   ├── consentService.ts    # Server-stamped UserConsent recording & version check
    │   │   │   └── accountDeletion.ts   # DPDP PII purge + Credit/Payment anonymization + HMAC tombstone retention
    │   │   └── audit/
    │   │       └── auditLogger.ts       # Append-only writer for SecurityAuditEvents
    │   ├── triggers/
    │   │   ├── callableWallet.ts        # getWalletSummary, claimWelcomeCredits, reserveAllowanceOrCredits, commitOrReleaseOperation
    │   │   ├── callableConsent.ts       # recordUserConsent
    │   │   ├── callableDeletion.ts      # deleteUserAccountData
    │   │   └── scheduledReconcile.ts    # Nightly ledger consistency & stale PENDING reservation expiry reaper
    └── test/
        ├── setup.ts                     # Firebase Auth + Named Firestore Emulator harness
        ├── ledgerConcurrency.test.ts    # Double-spend, reserve/commit/release, negative-balance prevention tests
        ├── idempotency.test.ts          # Duplicate txId / retry replay tests
        ├── welcomeTombstone.test.ts     # Double-claim, Gmail dot-normalization, post-delete re-claim block tests
        └── deletionRetention.test.ts    # Fresh auth check, PII erasure, anonymized ledger/tombstone verification
```

---

## 3. Collection & Schema Design (Consolidated vs. Separated Justification)

### 3.1 Architectural Consolidation & Separation Decisions

Rather than blindly creating 9 collections without considering Firestore's `1 MB` document limit, transaction contention, and client rule boundaries, each collection below is separated or consolidated intentionally:

| Collection Decision | Choice | Engineering & Security Justification |
|---|---|---|
| **`users/{uid}` vs `creditAccounts/{uid}`** | **SEPARATED** | Existing `firestore.rules:76-80` permits authenticated owners to `create`/`update` `users/{uid}` profiles (`email`, `displayName`). Keeping wallet balances and lifetime free quotas inside a **distinct `creditAccounts/{uid}` collection** (`allow write: if false`) prevents any client profile update from spoofing `welcomeGranted`, `adFreeStatus`, or `purchasedBalance`, while keeping existing user profile behavior unbroken. |
| **`wallets` + `entitlements` → `creditAccounts/{uid}`** | **CONSOLIDATED** | Consolidating credit buckets (`welcomeBalance`, `purchasedBalance`, `referralBalance`, `promotionalBalance`), lifetime free quotas (`5` PDF, `5` premium calcs, `1` policy scan, `2` card compares), and billing flags (`introPackPurchased`, `adFreeStatus`, `refundCount`) into one `creditAccounts/{uid}` doc halves Firestore transaction reads (`1` read vs `2`) and guarantees atomic consistency between balance, `adFreeStatus`, and `introPackPurchased`. |
| **`creditAccounts/{uid}/unlockedCardSets/{sigHash}`** | **SUBCOLLECTION** | CardMatch comparisons must track distinct sorted card sets so re-opening an unlocked comparison costs `0` extra credits. Keeping these hashes in a subcollection avoids unbounded array growth inside `creditAccounts/{uid}`. |
| **`creditTransactions/{txId}`** | **SEPARATED** | Ledger history grows unboundedly and must be **immutable (`allow create, update, delete: if false`)**. Keeping top-level `creditTransactions` keyed by `idempotencyKey` allows O(1) idempotency checks inside transactions plus clean owner queries (`uid + createdAt`) and nightly reconciliation scans. |
| **`paymentOrders/{orderId}` vs `purchaseTokens/{tokenHash}`** | **SEPARATED** | `paymentOrders` tracks commercial order states, INR/GST/Play fee accounting, and owner-visible receipts (`orderId` = Play `GPA.*` or internal UUID). `purchaseTokens` is keyed strictly by `sha256(purchaseToken)` with **zero client read/write access** to provide O(1) global cross-account replay locking (`docRef.get()` inside `runTransaction()`), ensuring User B can never replay User A's token and raw tokens are never logged. |
| **`paymentEvents/{eventId}`** | **SEPARATED** | Webhook/PubSub RTDN payloads arrive asynchronously, out-of-order, or duplicated. Storing an idempotent inbox keyed by `eventId` (`pubsubMessageId`) keeps raw external event payloads isolated (`zero client access`) from clean commercial `paymentOrders`. |
| **`refunds/{refundId}`** | **SEPARATED** | Play Voided Purchases/chargebacks require an immutable financial adjustment trail (`voidReason`, `creditsClawedBack`, `unrecoveredCreditDeficit`, `adFreeRevoked`) without overwriting historical order records or leaking internal fraud flags (`refundAbuseFlag`) to clients. |
| **`userConsent/{uid}`** | **SEPARATED** | DPDP Act 2023 & Play policy require tamper-proof, server-stamped consent versions (`termsVersion`, `privacyPolicyVersion`, `aiConsent`, `adsConsent`). Separating `userConsent/{uid}` (`server-write-only`) prevents clients from mutating consent history directly on `users/{uid}`. |
| **`securityAuditEvents/{eventId}`** | **SEPARATED** | High-volume append-only security/anomaly events (`APP_CHECK_FAIL`, `TOKEN_REPLAY`, `LEDGER_MISMATCH`) must have **zero client read/write access** and dedicated retention/alerting indexing. |
| **`identityClaimTombstones/{hmacHash}`** | **ADDITIONALLY REQUIRED** | Keyed by `HMAC-SHA256(pepper, normalizedIdentifier)` with zero plaintext PII. Required so deleting and re-creating an account honors DPDP PII erasure while blocking infinite `50` welcome-credit and `1` free policy-scan farming. |

---

### 3.2 Collection Schemas, Identifiers, States & Ownership Rules

#### 1. `users/{uid}` (`Users`)
- **Document ID:** Firebase Auth `uid`.
- **Ownership & Access:** Owner `read`; owner safe profile `create`/`update` preserved for backward compatibility (`email`, `displayName`); Cloud Functions set `accountStatus`, `linkedProviders`, `welcomeClaimedAt`.
- **Fields:**
  - `uid` (`string`, `== docId`)
  - `email` (`string`, existing rule compatibility; scrubbed on deletion)
  - `displayName` (`string`, optional)
  - `linkedProviders` (`array<string>`, e.g. `["google.com"]`)
  - `accountStatus` (`enum`: `"ACTIVE" | "SUSPENDED" | "DELETION_PENDING" | "DELETED"`)
  - `createdAt` (`timestamp`, immutable)
  - `updatedAt` (`timestamp`, `request.time` / serverTimestamp)

#### 2. `creditAccounts/{uid}` (`CreditAccounts`)
- **Document ID:** Canonical Firebase Auth `uid`.
- **Ownership & Access:** Owner `get` ONLY (`allow list, create, update, delete: if false`). Mutated solely inside Cloud Function `runTransaction()`.
- **Fields:**
  - `uid` (`string`)
  - `buckets` (`map`):
    - `welcomeBalance` (`int >= 0`, seeded `50` once via `welcomeGrant`)
    - `purchasedBalance` (`int >= 0`, from verified Play packs)
    - `referralBalance` (`int >= 0`, Phase H)
    - `promotionalBalance` (`int >= 0`, owner goodwill/campaign)
  - `totalBalance` (`int >= 0`, invariant `== sum(buckets)`)
  - `reservedCredits` (`int >= 0`, active in-flight holds)
  - `availableBalance` (`int >= 0`, invariant `== totalBalance - reservedCredits`)
  - `freeAllowances` (`map`):
    - `pdfExportsRemaining` (`int`, starts `5`, `>= 0`)
    - `pdfExportsReserved` (`int`, starts `0`, `>= 0`)
    - `premiumCalcsRemaining` (`int`, starts `5`, `>= 0`)
    - `premiumCalcsReserved` (`int`, starts `0`, `>= 0`)
    - `policyScansRemaining` (`int`, starts `1`, `>= 0`)
    - `policyScansReserved` (`int`, starts `0`, `>= 0`)
    - `cardComparesRemaining` (`int`, starts `2`, `>= 0`)
    - `cardComparesReserved` (`int`, starts `0`, `>= 0`)
  - `billingEntitlements` (`map`):
    - `introPackPurchased` (`boolean`, `false` initially)
    - `completedPaidPacksCount` (`int`, `0` initially)
    - `adFreeStatus` (`boolean`, `false` initially)
    - `adFreeGrantedAt` (`timestamp | null`)
    - `adFreeExpiresAt` (`timestamp | null`, per pending `D-02`)
    - `refundCount` (`int`, `0` initially)
    - `refundAbuseFlag` (`boolean`, `false`; `true` when `refundCount >= 2`)
  - `welcomeGranted` (`boolean`)
  - `version` (`int`, monotonically incremented by `+1` on every server mutation)
  - `updatedAt` (`timestamp`)
- *(Subcollection `creditAccounts/{uid}/unlockedCardSets/{sigHash}`: Owner `get`/`list`, server-write-only; stores `{ sigHash, cardIdsSorted, createdAt }`.)*

#### 3. `creditTransactions/{txId}` (`CreditTransactions`)
- **Document ID (`txId`):** Deterministic **`idempotencyKey`** (e.g., `welcome_${uid}`, `hold_${uid}_${clientRequestId}`, `commit_${uid}_${clientRequestId}`, `release_${uid}_${clientRequestId}`, `play_grant_${tokenHash}`, `play_void_${tokenHash}`).
- **Ownership & Access:** Owner `get` and `list` ONLY where `resource.data.uid == request.auth.uid`; **client writes strictly forbidden (`create, update, delete: if false`)**; server updates ONLY allowed on `HOLD` status transition (`PENDING_HOLD -> COMMITTED | RELEASED | EXPIRED`), never on committed grants/debits.
- **Transaction States:** `PENDING_HOLD`, `COMMITTED`, `RELEASED`, `EXPIRED`, `REVERSED`.
- **Fields:**
  - `txId` (`string`)
  - `uid` (`string`)
  - `idempotencyKey` (`string`)
  - `type` (`enum`: `"WELCOME_GRANT" | "PURCHASE_CREDIT" | "REFERRAL_GRANT" | "PROMO_GRANT" | "OPERATION_HOLD" | "OPERATION_COMMIT" | "OPERATION_RELEASE" | "ALLOWANCE_HOLD" | "ALLOWANCE_COMMIT" | "ALLOWANCE_RELEASE" | "REFUND_CLAWBACK" | "ADMIN_ADJUSTMENT"`)
  - `direction` (`enum`: `"CREDIT" | "DEBIT" | "HOLD" | "RELEASE"`)
  - `creditAmount` (`int >= 0`)
  - `allowanceFeature` (`enum | null`: `"PDF_EXPORT" | "PREM_CALC" | "POLICY_SCAN" | "CARD_COMPARE"`)
  - `bucketDelta` (`map`: `{ promotional, welcome, referral, purchased }`)
  - `balanceBefore` (`int`)
  - `balanceAfter` (`int`)
  - `reservedBefore` (`int`)
  - `reservedAfter` (`int`)
  - `featureCode` (`string`, e.g., `"CHAT_LITE"`, `"CHAT_PRO"`, `"DOC_SCAN"`, `"PLAY_500_INTRO"`)
  - `relatedOrderId` (`string | null`)
  - `parentHoldTxId` (`string | null`)
  - `status` (`string`)
  - `createdBy` (`string`, e.g., `"system:welcome"`, `"system:play_verify"`, `"admin:<uid>"`)
  - `createdAt` (`timestamp`), `finalizedAt` (`timestamp | null`)

#### 4. `paymentOrders/{orderId}` (`PaymentOrders`)
- **Document ID (`orderId`):** Google Play Order ID (`GPA.xxxx-...`) when issued, or deterministic server `ord_${uuid}` pre-verification.
- **Ownership & Access:** Owner `get`/`list` (`resource.data.uid == request.auth.uid`); **server-write-only**.
- **States:** `INITIATED`, `PENDING_PAYMENT`, `VERIFIED_GRANTED`, `CANCELED`, `VOIDED_REFUNDED`, `REJECTED_TAMPER`.
- **Fields:** `orderId`, `uid`, `provider` (`"GOOGLE_PLAY"`), `sku` (`"nexzy_credits_500_intro" | "nexzy_credits_500_repeat"`), `packCredits` (`500`), `grossAmountPaise` (`7900 | 4900`), `gstAmountPaise` (`1205 | 747`), `estimatedFeePaise` (`1004 | 623`), `estimatedNetPaise` (`5691 | 3530`), `currency` (`"INR"`), `purchaseTokenHash` (`sha256`), `obfuscatedAccountId` (`hmac`), `status`, `creditTransactionId`, `createdAt`, `verifiedAt`, `voidedAt`.

#### 5. `purchaseTokens/{tokenHash}` (`PurchaseTokens`)
- **Document ID (`tokenHash`):** `sha256(rawPurchaseToken)` (hex, 64 chars).
- **Ownership & Access:** **ZERO client read or write (`allow read, write: if false`)**.
- **States:** `PENDING`, `VERIFIED_CONSUMED`, `VOIDED`, `REJECTED`.
- **Fields:** `tokenHash`, `boundUid`, `orderId`, `sku`, `state`, `firstSeenAt`, `verifiedAt`, `voidedAt`.

#### 6. `paymentEvents/{eventId}` (`PaymentEvents`)
- **Document ID (`eventId`):** Pub/Sub `messageId` (or deterministic `rtdn_${sha256(rawData)}`).
- **Ownership & Access:** **ZERO client read or write**.
- **States:** `RECEIVED`, `PROCESSED`, `DUPLICATE_IGNORED`, `REJECTED_INVALID_AUTH`, `FAILED_RETRYABLE`.
- **Fields:** `eventId`, `source` (`"PLAY_RTDN_PUBSUB" | "VOIDED_PURCHASES_SWEEP"`), `notificationType` (`int`), `sku`, `purchaseTokenHash`, `payloadSha256`, `status`, `linkedOrderId`, `receivedAt`, `processedAt`.

#### 7. `refunds/{refundId}` (`Refunds`)
- **Document ID (`refundId`):** `play_void_${tokenHash}`.
- **Ownership & Access:** **ZERO client read/write** (user views refund status cleanly via `paymentOrders/{orderId}` or sanitized wallet callable).
- **States:** `DETECTED`, `CLAWBACK_APPLIED`, `DEFICIT_RECORDED`.
- **Fields:** `refundId`, `orderId`, `uid`, `purchaseTokenHash`, `refundSource` (`"PLAY_RTDN" | "PLAY_VOIDED_API"`), `voidReason`, `creditsGranted` (`500`), `creditsClawedBack` (`int`), `unrecoveredCreditDeficit` (`int >= 0`), `reversalTransactionId`, `adFreeRevoked` (`boolean`), `introPackFlagReset` (`boolean`), `processedAt`.

#### 8. `userConsent/{uid}` (`UserConsent`)
- **Document ID:** Canonical `uid`.
- **Ownership & Access:** Owner `get` ONLY (`allow list, write: if false`); updated strictly by `recordUserConsent` Cloud Function.
- **Fields:** `uid`, `termsVersion`, `privacyPolicyVersion`, `aiDataProcessingConsent` (`boolean`), `personalizedAdsConsent` (`boolean`), `marketingOptIn` (`boolean`), `latestRecordedAt` (`timestamp`), `auditTrail` (last `20` consent state transitions `{ type, version, granted, recordedAt }`).

#### 9. `securityAuditEvents/{eventId}` (`SecurityAuditEvents`)
- **Document ID:** Auto-generated UUID / Firestore auto ID.
- **Ownership & Access:** **ZERO client read/write**; readable only by `owner` custom-claim Admin Cloud Functions.
- **Fields:** `eventId`, `category` (`"WELCOME_GRANT" | "WELCOME_DENIED_TOMBSTONE" | "OP_RESERVE_FAIL" | "TOKEN_REPLAY" | "RTDN_ANOMALY" | "APP_CHECK_FAIL" | "AUTH_STALE" | "ACCOUNT_DELETED" | "LEDGER_MISMATCH"`), `severity` (`"INFO" | "WARN" | "HIGH" | "CRITICAL"`), `actorUidHash` (`string | null`), `targetUidHash` (`string | null`), `summary` (non-PII text), `metadata` (`map`, zero raw tokens/emails/phones), `createdAt` (`timestamp`).

#### 10. `identityClaimTombstones/{hmacHash}` (`IdentityClaimTombstones`)
- **Document ID:** `HMAC-SHA256(TOMBSTONE_HMAC_PEPPER, normalizedClaim)` (separate prefixes `em:`, `ph:`, `fb:`, `dev:` before hashing).
- **Ownership & Access:** **ZERO client read/write**.
- **Fields:** `hmacHash`, `claimType` (`"EMAIL" | "PHONE" | "FACEBOOK" | "DEVICE_INTEGRITY"`), `welcomeGranted` (`boolean`), `distinctAccountCount` (`int`, max `2` for device claims), `policyScansUsed` (`int`), `cardComparesUsed` (`int`), `pdfExportsUsed` (`int`), `createdAt`, `updatedAt`.

### 3.3 Required Composite Indexes (`firestore.indexes.json`)

| Collection | Fields Indexed (Order) | Purpose |
|---|---|---|
| `creditTransactions` | `uid ASC`, `createdAt DESC` | Paginated user wallet ledger history query |
| `creditTransactions` | `status ASC`, `createdAt ASC` | Scheduled reaper cleaning stale `PENDING_HOLD` locks (`> 5 min`) |
| `creditTransactions` | `uid ASC`, `status ASC`, `createdAt ASC` | Per-user reconciliation sweep |
| `paymentOrders` | `uid ASC`, `createdAt DESC` | User purchase & receipt history list |
| `paymentOrders` | `purchaseTokenHash ASC`, `status ASC` | Admin lookup & RTDN correlation |
| `securityAuditEvents` | `severity ASC`, `createdAt DESC` | Owner Admin security triage feed |
| `securityAuditEvents` | `category ASC`, `createdAt DESC` | Anomaly trend inspection (e.g., `TOKEN_REPLAY`, `LEDGER_MISMATCH`) |

---

## 4. Firestore Security Rules Design (`firestore.rules`)

Phase 1 upgrades `firestore.rules` with **strict least-privilege separation** while keeping existing `/users/{userId}` subcollections working seamlessly:

1. **Preserve Existing User Data & Subcollections (Zero Regression):**
   - Keep `/users/{userId}/savingsGoals/{goalId}`, `/users/{userId}/currencyConversions/{conversionId}`, and `/users/{userId}/reminders/{reminderId}` intact with identical validation signatures (`ReminderRepository.kt` sends `updatedAt` as epoch millis `int >= 0`; keep compatible until client migrates cleanly to `serverTimestamp()`, or accept both `int >= 0` and `timestamp <= request.time` without breaking existing installs).
   - Harden `/users/{userId}` `create` and `update` so clients may **only** touch safe profile keys (`keys().hasOnly(['email', 'displayName', 'preferredLanguage', 'createdAt', 'updatedAt'])`) — preventing clients from injecting `role`, `accountStatus`, or `welcomeGranted`!
2. **Enforce App Check + Auth Helper Readiness:**
   - Standard owner check `isOwner(userId)` continues checking `request.auth != null && request.auth.uid == userId`.
   - When Phase 1 goes live on Firebase App Check for Firestore, enable Firestore App Check enforcement in Firebase Console (after verifying all active clients carry Play Integrity App Check tokens).
3. **Server-Write-Only Financial & Audit Locks:**
   - `/creditAccounts/{userId}`: `allow get: if isOwner(userId); allow list, create, update, delete: if false;`
   - `/creditAccounts/{userId}/unlockedCardSets/{sigHash}`: `allow get, list: if isOwner(userId); allow write: if false;`
   - `/creditTransactions/{txId}`: `allow get: if isAuthenticated() && resource.data.uid == request.auth.uid; allow list: if isAuthenticated() && resource.data.uid == request.auth.uid; allow create, update, delete: if false;`
   - `/paymentOrders/{orderId}`: `allow get, list: if isAuthenticated() && resource.data.uid == request.auth.uid; allow create, update, delete: if false;`
   - `/userConsent/{userId}`: `allow get: if isOwner(userId); allow list, create, update, delete: if false;`
   - `/purchaseTokens/{tokenHash}`, `/paymentEvents/{eventId}`, `/refunds/{refundId}`, `/securityAuditEvents/{eventId}`, `/identityClaimTombstones/{hmacHash}`: **`allow read, write: if false;`** (Admin SDK bypasses rules on Cloud Functions only).
4. **Explicit Catch-All Deny:**
   - Add `match /{document=**} { allow read, write: if false; }` at the bottom of `firestore.rules` so no future unmapped collection can ever be exposed accidentally.

---

## 5. Cloud Function Inventory (Phase 1 Scope)

All Phase 1 Cloud Functions deploy as **2nd Gen (`firebase-functions/v2`)**, TypeScript, Node.js 22, region **`asia-south1` (Mumbai)**, targeting named Firestore DB `ai-studio-android-nexzymon-0922ad1f-b092-445b-8157-e095bea88ad9`.

| Function Name | Trigger Type | Auth & App Check | Purpose & Input/Output Contract |
|---|---|---|---|
| **`bootstrapAndClaimWelcome`** | `onCall` | Auth required + `enforceAppCheck: true` + `consumeAppCheckToken` (optional strict) | Idempotently creates `creditAccounts/{uid}` (if absent) and evaluates `identityClaimTombstones` for `50` one-time welcome credits. **Output:** `{ accountSnapshot, welcomeStatus: "GRANTED" \| "ALREADY_CLAIMED_ON_UID" \| "DENIED_TOMBSTONE" }`. |
| **`getWalletSummary`** | `onCall` | Auth required + `enforceAppCheck: true` | Returns authoritative `creditAccounts/{uid}`, eligible Play SKU (`intro` `₹79` vs `repeat` `₹49`), free allowances, `adFreeStatus`, and sanitized recent transactions/orders. |
| **`reserveCreditOrAllowance`** | `onCall` | Auth required + `enforceAppCheck: true` | Atomically reserves either `1` free allowance slot (`PDF_EXPORT`, `PREM_CALC`, `POLICY_SCAN`, `CARD_COMPARE`) or `creditCost` credits inside `creditAccounts/{uid}` using `clientRequestId` as idempotency key. **Output:** `{ holdTxId, fundingSource: "ALLOWANCE" \| "CREDITS", expiresAt }`. |
| **`finalizeCreditOperation`** | `onCall` | Auth required + `enforceAppCheck: true` | Transitions `PENDING_HOLD` -> `OPERATION_COMMIT` (deducting across buckets) OR `OPERATION_RELEASE` (restoring `100%` of hold on failure/cancel). Also handles idempotent `UNLOCK_CARD_SET` persistence for `CARD_COMPARE`. |
| **`recordUserConsent`** | `onCall` | Auth required + `enforceAppCheck: true` | Validates accepted policy/terms versions against allowed enum/config and writes server-timestamped `userConsent/{uid}` + audit entry. |
| **`deleteUserAccountData`** | `onCall` | Auth required + **`auth_time <= 300s` (5 min freshness check)** + `enforceAppCheck: true` | Atomically purges PII (`users/{uid}`, `savingsGoals`, `currencyConversions`, `reminders`, `unlockedCardSets`), updates `identityClaimTombstones` (`welcomeGranted`, `policyScansUsed`, `cardComparesUsed`, `pdfExportsUsed`), anonymizes financial `paymentOrders`/`creditTransactions`/`refunds` (scrubs PII while keeping tax/ledger integrity), emits `ACCOUNT_DELETED` audit event, and calls `admin.auth().deleteUser(uid)` **last**. |
| **`reapExpiredCreditHolds`** | `onSchedule` (`every 10 minutes`) | Internal Cloud Scheduler IAM only | Finds `creditTransactions` stuck in `PENDING_HOLD` older than `5` minutes (e.g., client crashed mid-PDF/AI call) and atomically releases `reservedCredits` / `*Reserved` back to the user with status `EXPIRED` — guaranteeing users never lose locked credits on network drops. |
| **`reconcileCreditLedgers`** | `onSchedule` (`every 24 hours` `02:30 IST`) | Internal Cloud Scheduler IAM only | Audits `creditAccounts` mutated in last 24h against committed `creditTransactions` deltas; writes `CRITICAL` `LEDGER_MISMATCH` to `securityAuditEvents` on any discrepancy. |

*(Phase C / D endpoints — `verifyAndConsumePlayPurchase`, `handlePlayRtdn` Pub/Sub, `reconcileVoidedPurchases`, `aiChatGateway`, `aiLoanScanGateway` — plug cleanly into `creditAccountRepo.ts` and `auditLogger.ts` built in Phase 1 without schema redesign.)*

---

## 6. Transaction, Concurrency & Idempotency Design

### 6.1 Idempotency Rules
- Every mutating callable **requires** a client-generated `clientRequestId` (UUIDv4, validated via Zod regex).
- Server derives deterministic transaction IDs:
  - Welcome grant: `welcome_${uid}`
  - Operation hold: `hold_${uid}_${clientRequestId}`
  - Hold commit: `commit_${uid}_${clientRequestId}`
  - Hold release: `release_${uid}_${clientRequestId}`
  - Future Play grant: `play_grant_${sha256(purchaseToken)}`
  - Future Play refund: `play_void_${sha256(purchaseToken)}`
- Inside `firestore.runTransaction()`:
  1. Read `txRef = db.collection('creditTransactions').doc(txId)` **before** any write.
  2. If `txRef.exists`: immediately return the previously stored result (`idempotent: true`) — zero duplicate credit deduction or grant on network retries or double-taps.

### 6.2 Bucket Consumption & Balance Invariants
1. **Strict Debit Priority:** `promotionalBalance` → `welcomeBalance` → `referralBalance` → `purchasedBalance`.
   - Ensures cash-purchased credits remain intact longest and simplifies refund accounting.
2. **Two-Phase Reservation State Machine:**
   ```text
   [No Hold] ──(reserve)──► [PENDING_HOLD: availableBalance -= cost, reservedCredits += cost]
                                │
             ┌──────────────────┼──────────────────┐
             ▼ (Success)        ▼ (App/Net Error)  ▼ (>5m Crash Reaper)
      [OPERATION_COMMIT]  [OPERATION_RELEASE]   [EXPIRED]
      totalBalance -= cost  reservedCredits -= cost  reservedCredits -= cost
      reservedCredits -= cost (0 net charge)        (0 net charge)
   ```
3. **Concurrency Guarantee:** Firestore Transactions enforce optimistic concurrency control (`version` check + document read locks on `creditAccounts/{uid}`). If `5` simultaneous requests race on a `50`-credit wallet for a `45`-credit operation, **Firestore automatically retries conflicting transactions; Transaction #1 commits (`available = 5`), and Transactions #2–#5 see `available < 45` and fail cleanly with `failed-precondition / INSUFFICIENT_CREDITS`**. `availableBalance >= 0` and `totalBalance >= 0` never break.

---

## 7. Account Deletion & Data Retention Design (DPDP Act 2023 Compliant)

### 7.1 Fixing the Existing `AccountDeletionManager.kt` Ordering Bug
Currently, `AccountDeletionManager.kt:366-416` deletes Firestore user subcollections *before* checking if `user.delete()` succeeds, leaving users with wiped cloud data if `RecentLoginRequired` fires and they cancel reauthentication.

**Phase 1 Target Deletion Sequence (`deleteUserAccountData`):**
1. **Pre-Flight Freshness Gate (Zero Deletes Yet):** Cloud Function inspects `context.auth.token.auth_time`. If `(nowSeconds - auth_time) > 300`, immediately reject with `FAILED_PRECONDITION (REAUTH_REQUIRED)` **before touching any document**. Client prompts reauthentication matching the active provider (Google now; Phone/FB in Phase B) and retries.
2. **Extract & Write Irreversible Tombstones First (inside Transaction/Batch):**
   - Derive `HMAC-SHA256(TOMBSTONE_HMAC_PEPPER, normalizedEmail / phone / providerId)`.
   - Upsert `identityClaimTombstones/{hmacHash}` recording `{ welcomeGranted, policyScansUsed, cardComparesUsed, pdfExportsUsed }` (zero raw email, phone, name, or UID stored).
3. **Purge Personal / User-Owned Cloud Collections:**
   - Recursively delete `/users/{uid}/savingsGoals/*`, `/users/{uid}/currencyConversions/*`, `/users/{uid}/reminders/*`, `/creditAccounts/{uid}/unlockedCardSets/*`, `/users/{uid}`, `/userConsent/{uid}`, and `/creditAccounts/{uid}`.
4. **Anonymize Retained Statutory Financial Records (If Any Exist):**
   - Retain `paymentOrders`, `refunds`, and `creditTransactions` only with `uid` scrubbed to `"DELETED_${sha256(uid + pepper).slice(0,16)}"` and zero personal metadata (`email`/`name`/`phone` absent) for statutory 8-year Indian GST/financial audit compliance.
5. **Emit Audit Event & Delete Firebase Auth User Last:**
   - Write non-PII `ACCOUNT_DELETED` entry to `securityAuditEvents`.
   - Call `admin.auth().deleteUser(uid)` **last** (if deletion fails mid-purge, Auth user stays valid so deletion can be safely retried idempotently).
6. **Client Local Wipe:** On `SUCCESS`, Android calls `AccountDeletionManager.deleteAllLocalData(context)` (and in later client patch, includes `financial_sync_meta` in `LOCAL_PREFERENCE_FILES`).

---

## 8. Security & Rules Test Plan (Automated CI + Emulator Verification)

All tests below run hermetically against the **Firebase Local Emulator Suite** (`auth:9099`, `firestore:8085`, `functions:5001`) with `npm test` inside `functions/` and root `node --test firestore.test.js`:

| Test Suite / File | Scenarios Covered | Pass Gate |
|---|---|---|
| **`firestore.test.js` (Rules Suite — Expanded)** | 1. Unauthenticated read/write denied on all collections (`users`, `savingsGoals`, `reminders`, `creditAccounts`, `creditTransactions`, `paymentOrders`, `userConsent`).<br>2. Cross-user read/write isolation (`Alice` cannot read/list `Bob`'s `creditTransactions`, `paymentOrders`, `creditAccounts`, `reminders`).<br>3. Client write blocking: `Alice` fails with `PERMISSION_DENIED` on direct `create`/`update`/`delete` to `creditAccounts/{alice}`, `creditTransactions/*`, `paymentOrders/*`, `purchaseTokens/*`, `paymentEvents/*`, `refunds/*`, `userConsent/{alice}`, `securityAuditEvents/*`, `identityClaimTombstones/*`.<br>4. `Alice` cannot inject `welcomeGranted` or `role` into `users/{alice}`.<br>5. Existing `savingsGoals`, `currencyConversions`, and `reminders` owner CRUD continues passing cleanly.<br>6. Unmapped collection `/arbitrary/doc` denied by catch-all rule. | `100%` pass (`0` failures) |
| **`welcomeTombstone.test.ts`** | 1. New verified UID gets `50` welcome credits once (`creditTransactions/welcome_{uid}` written).<br>2. Calling `bootstrapAndClaimWelcome` twice returns existing account with `+0` extra credits.<br>3. Gmail dot-alias (`a.bc@gmail.com` vs `abc@gmail.com`) resolves to same HMAC tombstone.<br>4. Deleting account and creating a new UID with same email/phone blocks double `50` welcome grant (`welcomeStatus == DENIED_TOMBSTONE`) and preserves used free quotas. | `100%` pass |
| **`ledgerConcurrency.test.ts`** | 1. `Promise.all` firing `5` concurrent `45`-credit holds on a `50`-credit account succeeds **strictly once** (`available = 5`), rejecting `4` with `INSUFFICIENT_CREDITS`.<br>2. `commit` drains `promotional -> welcome -> referral -> purchased` strictly in priority order.<br>3. `release` restores `100%` of credits/allowance (`0` net loss).<br>4. `reapExpiredCreditHolds` recovers abandoned holds `> 5m` old. | `100%` pass |
| **`idempotency.test.ts`** | Replaying identical `clientRequestId` on `reserveCreditOrAllowance`, `finalizeCreditOperation`, and `recordUserConsent` returns identical response with `0` duplicate ledger rows. | `100%` pass |
| **`deletionRetention.test.ts`** | 1. Stale `auth_time > 5m` rejects `deleteUserAccountData` with zero documents deleted.<br>2. Fresh token deletes all `/users/{uid}/**`, `creditAccounts/{uid}`, `userConsent/{uid}`, and Auth record, creates `identityClaimTombstones`, anonymizes `paymentOrders`, and preserves ledger reconciliation invariant. | `100%` pass |
| **Static Security Checks (CI)** | ESLint (`no-floating-promises`), TypeScript `tsc --noEmit`, `git grep` ensuring zero `serviceAccountKey.json`, raw private keys, or `TOMBSTONE_HMAC_PEPPER` inside `app/` or `functions/src/`. | `0` warnings/errors |

---

## 9. Firebase Operating Cost Estimate & Assumptions (Phase 1 Infra Baseline)

Baseline currency: **`₹92.50 / USD`**. Covers **Phase 1 Backend Foundation overhead** (`Functions v2`, `Firestore`, `App Check / Play Integrity`, `Secret Manager`, `Cloud Scheduler`); excludes Phase B SMS OTP and Phase D Gemini token COGS modeled separately in `docs/CREDIT_UNIT_ECONOMICS.md`.

### Explicit Operational Assumptions
- **Active Users:** Each active monthly user triggers avg `4` backend calls/month (`bootstrap/wallet`, `2` allowance/consent/ledger ops) = `~12` Firestore reads + `~5` Firestore writes per MAU/month; nightly reconciliation scans only accounts modified in the prior 24h (`~10%` of MAU/day).
- **GCP Free Tier Per Billing Account (Blaze Plan):** `2,000,000` Cloud Function invocations/mo, `400,000` GB-sec, `50,000` Firestore reads/day, `20,000` Firestore writes/day, `1 GiB` storage, `10,000` Play Integrity App Check tokens/day, `6` Secret Manager active secret versions.

| Scale Tier | Cloud Functions v2 + Scheduler (`asia-south1`) | Firestore Named DB (Reads / Writes / Storage) | Secret Manager + Cloud Logging + Pub/Sub | App Check / Play Integrity | Estimated Phase 1 Monthly Infra Cost (INR) |
|---|---:|---:|---:|---:|---|
| **1,000 MAU** (`~4k` invocations/mo) | **`₹0`** *(within 2M free tier)* | **`₹0`** *(within 1.5M reads / 600k writes/mo free tier)* | **`₹0–₹30`** | **`₹0`** | **`₹0 – ₹50 / month`** |
| **10,000 MAU** (`~40k` invocations/mo) | **`₹0–₹100`** *(within free tier, minor egress)* | **`₹50–₹200`** *(burst days exceeding 20k writes/day)* | **`₹50–₹150`** | **`₹0`** | **`₹100 – ₹450 / month`** |
| **50,000 MAU** (`~200k` invocations/mo) | **`₹300–₹750`** | **`₹600–₹1,400`** | **`₹200–₹400`** | **`₹0–₹100`** | **`₹1,100 – ₹2,650 / month`** |
| **100,000 MAU** (`~400k` invocations/mo) | **`₹750–₹1,600`** | **`₹1,400–₹3,000`** | **`₹400–₹800`** | **`₹100–₹250`** | **`₹2,650 – ₹5,650 / month`** |

**Cost Guardrails Required in Phase 1:**
1. Set GCP Billing Budget Alerts at **`₹500`**, **`₹2,000`**, and **`₹5,000`** (`50% / 80% / 100%`) tied to owner email.
2. Cap Cloud Functions `maxInstances` (e.g., `20` per callable in v1.0) and Cloud Logging retention (`30` days; exclude noisy info-level read logs).

---

## 10. Deployment & Rollback Strategy

### 10.1 Environment Separation & Safe Rollout Sequence
1. **Provision Separate Staging Firebase Project (Strongly Recommended):** Create `nexzymoney-staging` (`asia-south1`) mirroring named DB ID / rules / functions before touching production `gen-lang-client-0264727022`.
2. **Pre-Deployment Gate:** Pass `firestore.test.js` + all `functions/test/*.test.ts` in CI using Firebase Emulator Suite.
3. **Order of Operations on Production (`gen-lang-client-0264727022`):**
   - **Step 1 (Secrets & Indexes):** Populate Secret Manager (`TOMBSTONE_HMAC_PEPPER`) and deploy `firestore.indexes.json` first (indexes build asynchronously with zero downtime).
   - **Step 2 (Security Rules):** Deploy `firestore.rules` to named DB `ai-studio-android-nexzymon-0922ad1f-b092-445b-8157-e095bea88ad9`. *Zero impact on live Android v1.0 clients because existing `/users/{uid}/savingsGoals|currencyConversions|reminders` paths remain backward-compatible.*
   - **Step 3 (Cloud Functions v2):** Deploy `functions/` (`--only functions`) with `enforceAppCheck: true`. Verify Play Integrity App Check SHA-256 fingerprints (`debug` & Play App Signing keys) are registered in Firebase App Check console **before** turning on strict Firestore/Callable enforcement!
   - **Step 4 (Smoke Verification):** Execute `getWalletSummary` and `bootstrapAndClaimWelcome` from an Internal Testing release APK signed with Play App Signing key; confirm `SecurityAuditEvents` logs clean `WELCOME_GRANT` and App Check passes.

### 10.2 Rollback Playbook
| Failure Mode | Immediate Rollback Action (< 5 Minutes) | Data Safety Guarantee |
|---|---|---|
| **Client Sync Regression (`savingsGoals` / `reminders`)** | `firebase deploy --only firestore:rules` from previous tagged commit (`firestore.rules` backup). | Zero data deleted; rules rollback is atomic and instant. |
| **Cloud Function Bug / High Error Rate** | Re-deploy previous `functions/` Git tag **or** Cloud Run revision traffic shift `100% -> previous healthy revision`. | In-flight holds auto-recover via `reapExpiredCreditHolds`; idempotency keys prevent double writes on client retry. |
| **App Check False Rejections (Signing Key Mismatch)** | Temporarily un-enforce App Check per-callable (`APP_CHECK_MONITOR_ONLY` / Firebase Console toggle to *Unenforced*) while registering missing Play App Signing SHA-256, without disabling Firebase Auth checks. | User authentication and Firestore owner rules remain enforced throughout. |

---

## 11. Dependencies & Owner Approvals Required Before Implementation

### 11.1 Infrastructure & Tooling Prerequisites
- **Firebase Blaze Plan** enabled on `gen-lang-client-0264727022` (required for Cloud Functions v2, Cloud Secret Manager, Cloud Scheduler, and Pub/Sub).
- **Google Play Console App Signing SHA-256 + Debug SHA-256** registered in **Firebase Console → App Check → Play Integrity** (currently `app/google-services.json` shows one SHA-1 `1c0bac1ccf3e391515066505de18b160e13673bb`; release Play App Signing SHA-256 must be verified in Console).
- **Node.js 22 LTS** + `firebase-tools` CLI + Java 21 (for Firebase Emulator Suite in CI).
- **Secret Generation:** `TOMBSTONE_HMAC_PEPPER` (`32+` byte `CSPRNG` hex string stored exclusively in Google Cloud Secret Manager).

### 11.2 Owner Decisions Required From `docs/DECISION_REGISTER.md` Before Writing Phase 1 Backend Code
| Decision ID | Decision Topic | Blocking Impact on Phase 1 |
|---|---|---|
| **`D-01`** | **Credit Pack Repeat Eligibility on Refund** | Defines `introPackPurchased` reset rule inside `creditAccountRepo.ts` (`non-refunded ₹79` vs permanent abuse block). |
| **`D-02`** | **Ad-Free Entitlement Duration (`adFreeStatus`)** | Defines whether `adFreeExpiresAt` stays `null` (lifetime after 1st non-refunded pack) or `now + 180 days`. |
| **`D-03`** | **Weighted AI Credit Cost Schedule** | Fixes server constant table (`5 / 10 / 20 / 45 / 75`) used by `reserveCreditOrAllowance` so `₹49` repeat margin stays `>= 50%` in 2027. |
| **`D-04`** | **Exact `5` Premium Calculator IDs** | Populates allowlist of calculator IDs subject to the `5` lifetime free uses (`premiumCalcsRemaining`) and `10`-credit charge. |
| **`D-06`** | **Guest Mode Policy for Free Allowances (`5` PDF / `2` CardMatch Compares)** | Determines whether guest users can consume `1–2` local PDFs before sign-in or must authenticate first before `reserveCreditOrAllowance`. |
| **`D-11` / Staging** | **Owner Confirmation of Staging Project & GCP Billing Alerts** | Authorizes Blaze billing alert thresholds (`₹500 / ₹2,000 / ₹5,000`) and staging Firebase project setup. |

---

## 12. Phase 1 Acceptance Criteria

Phase 1 (**Secure Firebase Backend Foundation**) is complete **ONLY** when all `10` gates below are verified with recorded evidence:

1. **Named Database Parity:** All Cloud Functions and Rules deploy cleanly to `ai-studio-android-nexzymon-0922ad1f-b092-445b-8157-e095bea88ad9` (verified via write + read round-trip in Emulator & Staging).
2. **Zero Client Balance Authority:** Rules emulator tests confirm `100%` `PERMISSION_DENIED` for any direct Android/client write to `creditAccounts`, `creditTransactions`, `paymentOrders`, `paymentEvents`, `refunds`, `purchaseTokens`, `userConsent`, `securityAuditEvents`, and `identityClaimTombstones`.
3. **Auth & App Check Enforcement:** Unauthenticated requests (`401`) and missing/invalid App Check requests (`401/403`) are rejected on all protected Callables.
4. **Concurrency Safety Proven:** Parallel stress test (`>= 5` simultaneous debits against insufficient balance) commits at most valid balance and maintains `availableBalance >= 0`, `totalBalance >= 0`.
5. **Idempotency Proven:** Duplicate retries of `bootstrapAndClaimWelcome`, `reserveCreditOrAllowance`, and `finalizeCreditOperation` with identical `clientRequestId` produce `0` duplicate ledger rows or balance mutations.
6. **Zero-Loss Failure Recovery:** Forced failure/cancellation transitions `PENDING_HOLD` → `OPERATION_RELEASE` (`0` credits deducted), and scheduled `reapExpiredCreditHolds` recovers abandoned holds `> 5m`.
7. **Anti-Farming Tombstone Proven:** Re-registering after account deletion preserves used free quotas and blocks claiming a second `50`-credit welcome bonus (`HMAC` tombstone with zero plaintext PII).
8. **Backward Compatibility Verified:** Existing `ReminderRepository` sync, `Room v7` offline database, all `45` calculator engines, and `GoogleAuthManager` Google Sign-In continue passing all Android tests with zero schema regressions.
9. **Audit & Reconciliation Verified:** Nightly `reconcileCreditLedgers` passes `100%` (`sum(committed deltas) == creditAccounts.totalBalance`), and all sensitive state transitions emit sanitized `SecurityAuditEvents`.
10. **Zero Embedded Secrets:** Static scan verifies zero service-account JSONs, HMAC peppers, or production API keys inside `app/`, `functions/src/`, or version control.
