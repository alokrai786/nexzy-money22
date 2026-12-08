# NexzyMoney — Prompt 9B.1: Secure Firebase Backend Architecture Review

**Review Date:** December 6, 2026  
**Target System:** NexzyMoney Android (`com.aistudio.nexzymoney.vpxqra`, `targetSdk 36`) + Firebase Project `gen-lang-client-0264727022` (`asia-south1`)  
**Reviewed Baseline:** `docs/PROMPT_9B_BACKEND_FOUNDATION_IMPLEMENTATION_PLAN.md` & `docs/PROMPT_9A_SECURITY_REVENUE_ARCHITECTURE_AUDIT.md`  
**Review Mode:** **STRICTLY READ-ONLY** — zero modifications made to Kotlin code, Room schemas, Firestore rules, Gradle files, or live Firebase resources.  
**Final Architecture Verdict:** **`READY AFTER OWNER DECISIONS`** *(contingent on applying the 8 mandatory architectural refinements identified in §2 and securing the unresolved commercial/infrastructure approvals in `docs/PROMPT_9B1_OWNER_DECISIONS.md`)*.

---

## 1. Executive Architecture Assessment

The Phase 1 architecture proposed in `PROMPT_9B` chooses the right platform primitives for an Indian consumer fintech app operating on micro-pack unit economics (`₹79` first pack / `₹49` repeat pack, `500` credits each, no subscriptions): **Firebase Cloud Functions v2 (`asia-south1`)**, **named Cloud Firestore**, **Firebase Authentication**, **Firebase App Check (Play Integrity)**, and **Google Cloud Secret Manager**, while retaining **Room (`AppDatabase` v7)** for all `45` deterministic offline calculators.

However, a rigorous fintech security and distributed-systems audit of `PROMPT_9B` uncovered **8 concrete architectural flaws and missing specifications** that **must be corrected before implementation begins**:

1. **Client-Driven `OPERATION_RELEASE` Abuse Vector:** Exposing a generic `finalizeCreditOperation(RELEASE)` callable to Android lets a modified client use a local allowance/feature and request a credit refund afterward. Only trusted backend services may release or commit holds; local client-only unlocks must use single-step atomic consumption.
2. **Mutable Status Updates Inside `creditTransactions`:** Updating `PENDING_HOLD` documents inside `creditTransactions` breaks true append-only immutability and complicates ledger summation. Ephemeral holds belong in a separate `creditHolds` collection, keeping `creditTransactions` 100% write-once immutable.
3. **Unbounded Nightly Reconciliation Cost (`O(N²)` Reads):** Re-summing every historical `creditTransactions` row for active accounts every 24h becomes cost-prohibitive at scale. Checkpointed delta reconciliation (`ledgerCheckpoints`) is required.
4. **Missing Background RTDN Attribution Path:** In India Play Billing, `UPI PENDING` purchases frequently settle minutes/hours after the app closes. Without an `obfuscatedAccountHash -> uid` reverse lookup (or server-stored pre-checkout mapping), background Play RTDN messages cannot reliably resolve `uid`.
5. **Unsecured Pub/Sub Push Risk vs Private Trigger:** `PROMPT_9B` did not lock down RTDN webhook transport (`onMessagePublished` IAM-private Pub/Sub trigger vs OIDC JWT validation).
6. **HMAC Tombstone Key Rotation Blind Spot:** Single-key `HMAC-SHA256` tombstones without `pepperVersion` cannot rotate `TOMBSTONE_HMAC_PEPPER` without breaking historical anti-farming continuity.
7. **Incomplete DPDP Audit Beyond Live Firestore:** Claiming DPDP compliance requires addressing Cloud Logging zero-PII scrubbing, Firestore PITR/backup retention SLAs (`7 days`), and existing `AccountDeletionManager` client-delete rules.
8. **Missing Android API & Offline Migration Contract:** `firebase-functions` client DTOs, retry/backoff semantics, and `AITokenManager` migration steps were unspecified.

With these 8 refinements incorporated below, the architecture is sound, economical, and implementation-ready once owner decisions are signed off.

---

## 2. Existing-Plan Gap Analysis (`PROMPT_9B` Critique)

| # | Area in `PROMPT_9B` | Identified Architectural Defect / Gap | Severity | Mandatory Correction Applied in `9B.1` |
|---|---|---|---|---|
| **G-01** | §5 `finalizeCreditOperation` | Exposes client-callable `RELEASE` on holds; compromised client could abuse hold/release or abandon holds until reaper runs after obtaining partial outputs. | **CRITICAL** | Remove generic client `finalizeCreditOperation(RELEASE)`. Server-executed features (`aiChatGateway`, `aiLoanScanGateway`) run `reserve → execute → commit/release` purely server-side. Client-rendered metered features (`6th+` PDF, `6th+` Premium Calc, `3rd+` CardCompare) use atomic single-step **`consumeAllowanceOrCredits`**. |
| **G-02** | §3.2 #3 `creditTransactions` | Mixes mutable `PENDING_HOLD` transitions (`PENDING_HOLD -> COMMITTED/RELEASED/EXPIRED`) inside the same collection as permanent ledger entries. | **HIGH** | Split into **`creditHolds/{holdId}`** (ephemeral lock table swept by reaper) and **`creditTransactions/{txId}`** (strictly write-once immutable financial ledger). |
| **G-03** | §5 `reconcileCreditLedgers` | Scans full transaction history per user on every modified account (`O(N)` per user per day). | **HIGH** | Introduce **`ledgerCheckpoints/{uid}`** storing `{ lastReconciledAt, verifiedBalanceSnapshot, lastTxId }`. Daily job reconciles only transactions after `lastReconciledAt`. |
| **G-04** | §3.2 #4 `paymentOrders` & §5 | Uses Play `GPA.*` as doc ID (unavailable pre-checkout or on early pending/failures) and lacks reverse resolution of `obfuscatedExternalAccountId` -> `uid` for closed-app UPI RTDN completions. | **HIGH** | Key `paymentOrders` by deterministic internal/hashed token or order key (`ord_${sha256(token)}` or pre-created session UUID) and maintain **`accountHashes/{hmacUid}`** (`uid` lookup) so background RTDN always credits the right `uid`. |
| **G-05** | §10 / §5 RTDN Transport | Deferred RTDN auth verification details; HTTP webhook without strict OIDC Pub/Sub verification invites forged credit grants. | **CRITICAL** | Use Firebase Cloud Functions v2 **`onMessagePublished` (`Pub/Sub` private eventarc trigger)** instead of a public HTTPS URL—eliminating unauthenticated HTTP spoofing entirely. |
| **G-06** | §3.2 #10 & §7 `identityClaimTombstones` | Missing `pepperVersion` and unverified email check (`email_verified`); rotating `TOMBSTONE_HMAC_PEPPER` would orphan all tombstones, and unverified provider emails could cause false tombstones. | **HIGH** | Require verified claim (`google.com`, `phone`, or `email_verified == true`), prefix versioned keys (`v1:em:<hmac>`), store `pepperVersion`, and check active + previous pepper during rotation windows. |
| **G-07** | §7 DPDP & `firestore.rules` | Leaves client `allow delete: if isOwner(userId)` active on `/users/{uid}`, allowing old/bypassing clients to delete `/users/{uid}` without tombstones/audit logs; omits Cloud Logging & PITR SLA scope. | **HIGH** | Lock client `allow delete: if false` on `/users/{uid}` once `deleteUserAccountData` is enabled (gate via version/rollout), mandate zero PII in Cloud Logging (`uidHash` only), and state PITR `7`-day encrypted backup purge window in Privacy Policy. |
| **G-08** | §9 & Android Sync | No Android Kotlin API contract, error codes, offline degradation spec, or `AITokenManager` migration path; no `env` separation config (`firebase.json` multi-project aliases). | **MEDIUM** | Defined complete API contract (§9), error codes, offline policy (`45` free calculators stay `100%` offline), `.firebaserc` staging/prod isolation, and dual-phase client rollout. |

---

## 3. Recommended Backend Architecture

### 3.1 Firebase & GCP Infrastructure Design

1. **Named Firestore Targeting (Zero `(default)` Risk):**
   - Exact DB ID verified in `firebase.json:3` and `firebase_applet_config.xml:3`: **`ai-studio-android-nexzymon-0922ad1f-b092-445b-8157-e095bea88ad9`**.
   - Wrap initialization in a single mandatory module `functions/src/config/firebase.ts`:
     ```ts
     export const db = getFirestore(getApp(), requireEnv("FIRESTORE_DATABASE_ID"));
     ```
     Startup fails fast if `FIRESTORE_DATABASE_ID` is unset or equals `"(default)"`.
2. **Cloud Functions v2 Architecture (`asia-south1`, Node.js 22, TypeScript strict):**
   - Trigger types:
     - **HTTPS Callables (`onCall`):** Protected by `enforceAppCheck: true`, Firebase Auth ID Token verification, Zod payload validation, and per-function service-account IAM.
     - **Pub/Sub Eventarc (`onMessagePublished`):** Private Google Play RTDN subscriber (`play-rtdn-notifications` topic). No public HTTP endpoint exposed.
     - **Cloud Scheduler (`onSchedule`):** Private IAM-invoked background jobs (`reapExpiredCreditHolds`, `reconcileCreditLedgers`, `reconcileVoidedPurchases`).
3. **Authentication, App Check & IAM Least Privilege:**
   - **Firebase Authentication (+ Identity Platform Upgrade):** Preserves existing Google Sign-In (`GoogleAuthManager.kt`) in Phase 1; enables future Phone OTP SMS budgets/quotas (Phase B) and Admin TOTP MFA (Phase E).
   - **App Check Enforcement:** Every client-facing Callable sets `enforceAppCheck: true`. Note that `FirebaseAppCheckManager.kt:98-106` uses `RecaptchaAppCheckProviderFactory` as a runtime fallback if Play Integrity init throws; therefore, **high-risk Callables (`deleteUserAccountData`, future `requestPhoneOtp`, `claimReferral`)** should verify Play Integrity attestation or App Check token presence and log fallback frequency to `SecurityAuditEvents`.
   - **Least-Privilege Runtime Service Accounts:** Do **not** run functions under the default Compute Engine / App Engine Editor service account. Bind dedicated function service accounts with strictly scoped roles:
     - `nexzy-wallet-sa`: `roles/datastore.user` (scoped to project), `roles/secretmanager.secretAccessor` (on `TOMBSTONE_HMAC_PEPPER` only).
     - `nexzy-billing-sa`: `roles/datastore.user`, `roles/secretmanager.secretAccessor` (on Play Developer API credential if needed, or dedicated Play Console-linked SA).
     - **Zero** `roles/editor` or `roles/owner` on any Cloud Function runtime.
4. **Secret Manager Governance:**
   - Secrets stored exclusively in Google Cloud Secret Manager (`asia-south1` / automatic replication):
     - `TOMBSTONE_HMAC_PEPPER_V1` (and optional `_PREV` during rotation)
     - `ACCOUNT_HASH_PEPPER_V1` (for `obfuscatedAccountId` & `uidHash` in logs/Play API)
     - `PLAY_DEVELOPER_API_CREDENTIALS` (if dedicated service account JSON is needed outside workload identity)
   - Never stored in `.env`, `gradle.properties`, `app/`, or `functions/src/`.
5. **Environment Separation (`dev` / `staging` / `prod`):**
   - **Local Dev:** Firebase Local Emulator Suite (`auth:9099`, `firestore:8085`, `functions:5001`, `pubsub:8086`), `projectId = "demo-nexzymoney"`.
   - **Staging (`nexzymoney-staging`):** Separate Firebase project with separate named DB, Play License Testing internal track, Debug/Staging App Check tokens, `₹200` GCP billing cap.
   - **Production (`gen-lang-client-0264727022`):** Separate `.firebaserc` alias `prod`, Play App Signing SHA-256 enforced in App Check, strict `enforceAppCheck: true`, Cloud Monitoring alerts.
6. **Logging, Monitoring & Alerting:**
   - Structured JSON logs via `firebase-functions/logger` using **`uidHash` (`HMAC(uid).slice(0,16)`) ONLY** — **never** log raw `uid`, email, phone, `purchaseToken`, or prompt text to Cloud Logging.
   - Cloud Monitoring Alerts:
     - Callable `5xx` error rate `> 1%` over `5 min`
     - Any `CRITICAL` write to `securityAuditEvents` (`LEDGER_MISMATCH`, `TOKEN_REPLAY`)
     - App Check rejection spike (`> 5%` of calls)
     - Daily billing / invocation anomaly alerts (`₹500 / ₹2,000 / ₹5,000`).

---

## 4. Firestore Collection & Schema Design (Refined `9B.1` Model)

All collections below reside in the named database `ai-studio-android-nexzymon-0922ad1f-b092-445b-8157-e095bea88ad9`. Existing user subcollections (`users/{uid}/savingsGoals`, `currencyConversions`, `reminders`) remain backward-compatible.

| Collection (Doc ID) | Purpose | Key Fields | Ownership & Client Read | Client Write | Composite Indexes | Retention & Hot-Doc Notes |
|---|---|---|---|---|---|---|
| **`users/{uid}`** (`uid`) | Safe user profile & active status | `uid`, `email` (legacy compat), `displayName`, `linkedProviders[]`, `accountStatus` (`ACTIVE\|DELETED`), `createdAt`, `updatedAt` | Owner (`read`) | Limited `create`/`update` on safe fields ONLY (`email`, `displayName`, `updatedAt`); **`delete: if false`** post-migration | None required (`1:1` doc get) | Deleted on account deletion. Low write rate (`1:1` per user, zero hot-doc risk). |
| **`creditAccounts/{uid}`** (`uid`) | Backend-authoritative wallet buckets, lifetime quotas & entitlements | `uid`, `buckets: { welcomeBalance, purchasedBalance, referralBalance, promotionalBalance }`, `totalBalance`, `reservedCredits`, `availableBalance`, `freeAllowances: { pdfExportsRemaining, premiumCalcsRemaining, policyScansRemaining, cardComparesRemaining }`, `billingEntitlements: { introPackPurchased, completedPaidPacksCount, adFreeStatus, adFreeExpiresAt, refundCount, refundAbuseFlag }`, `welcomeGranted`, `version`, `updatedAt` | Owner (`get` only; `list: if false`) | **`false` (Server Transaction ONLY)** | None (`1:1` doc get) | Purged on account deletion (after tombstones written). **Hot-doc check:** `1` user cannot exceed `~1 write/sec` (well within Firestore's `1 write/sec` sustained guideline per doc). |
| **`creditAccounts/{uid}/unlockedCardSets/{sigHash}`** (`sha256`) | Durable cache of unlocked CardMatch comparison sets | `sigHash`, `cardIdsSorted[]`, `createdAt` | Owner (`get, list`) | **`false`** | None | Purged on account deletion. Avoids unbounded array growth inside `creditAccounts/{uid}`. |
| **`creditHolds/{holdId}`** (`hold_${uid}_${clientReqId}`) | Ephemeral in-flight locks for **server-executed** AI ops (`reserve -> execute -> finalize`) | `holdId`, `uid`, `featureCode`, `creditCost`, `allowanceFeature`, `status` (`ACTIVE\|COMMITTED\|RELEASED\|EXPIRED`), `createdAt`, `expiresAt` (`+5 min`), `finalizedAt` | **`false`** (internal lock state) | **`false`** | `status ASC, expiresAt ASC` (reaper); `uid ASC, status ASC` | TTL / Auto-purged `30 days` after finalization via Firestore TTL policy on `ttlExpireAt`! |
| **`creditTransactions/{txId}`** (`idempotencyKey`) | **100% Append-Only Immutable** financial & quota ledger | `txId`, `uid`, `idempotencyKey`, `type` (`WELCOME_GRANT\|PURCHASE_CREDIT\|AI_DEBIT\|FEATURE_DEBIT\|REFUND_CLAWBACK\|ADMIN_ADJUSTMENT`), `direction` (`CREDIT\|DEBIT`), `creditAmount`, `bucketDelta`, `balanceBefore`, `balanceAfter`, `allowanceDelta`, `featureCode`, `relatedOrderId`, `relatedHoldId`, `createdBy`, `createdAt` | Owner (`get, list` filtered by `uid == auth.uid`) | **`false` (`create, update, delete: if false`)** | `uid ASC, createdAt DESC` (history); `uid ASC, createdAt ASC` (checkpoint delta) | If user deletes account & has **paid packs**, retain **8 years** anonymized (`uid` scrubbed to `DEL_${uidHash}`); if free-only, purge after `90 days` or anonymize cleanly. |
| **`ledgerCheckpoints/{uid}`** (`uid`) | Stores last verified ledger reconciliation state | `uid`, `verifiedTotalBalance`, `verifiedBucketTotals`, `lastReconciledAt`, `lastTxCreatedAt` | **`false`** | **`false`** | None (`1:1` lookup) | Avoids `O(N²)` full-history reads during nightly reconciliation. |
| **`accountHashes/{hmacUid}`** (`HMAC(uid)`) | Privacy-preserving reverse lookup from Play `obfuscatedExternalAccountId` to `uid` | `hmacUid`, `uid`, `createdAt` | **`false`** | **`false`** | None (`O(1)` lookup) | Enables closed-app Play RTDN background UPI settlement without scanning `users`! Deleted on account deletion. |
| **`paymentOrders/{orderKey}`** (`ord_${clientOrTokenKey}`) | Commercial Play order lifecycle & GST accounting | `orderKey`, `playOrderId` (`GPA.* \| null`), `uid`, `provider` (`GOOGLE_PLAY`), `sku`, `packCredits` (`500`), `grossPaise`, `gstPaise`, `feePaise`, `netPaise`, `currency` (`INR`), `purchaseTokenHash`, `status` (`INITIATED\|PENDING\|VERIFIED_GRANTED\|CANCELED\|VOIDED`), `creditTxId`, `createdAt`, `verifiedAt`, `voidedAt` | Owner (`get, list` filtered by `uid == auth.uid`) | **`false`** | `uid ASC, createdAt DESC`; `playOrderId ASC`; `purchaseTokenHash ASC` | Retained **8 years** anonymized if settled/refunded (Indian GST / statutory tax audit); `INITIATED` abandoned drafts expire after `30 days`. |
| **`purchaseTokens/{tokenHash}`** (`sha256(token)`) | O(1) global cross-account Play token replay lock | `tokenHash`, `boundUid`, `orderKey`, `sku`, `state` (`PENDING\|VERIFIED_CONSUMED\|VOIDED`), `firstSeenAt`, `verifiedAt`, `voidedAt` | **`false`** | **`false`** | None (`O(1)` lock inside `runTransaction`) | Retained **8 years** (contains zero PII—only `sha256(token)` and anonymized `DEL_*` ref after deletion) to block token replay even post-deletion. |
| **`paymentEvents/{eventId}`** (`pubsubMessageId`) | Idempotent Play RTDN / Voided API inbox | `eventId`, `source` (`PLAY_RTDN\|VOIDED_SWEEP`), `notificationType`, `purchaseTokenHash`, `payloadSha256`, `status` (`RECEIVED\|PROCESSED\|DUPLICATE\|FAILED`), `receivedAt`, `processedAt` | **`false`** | **`false`** | `status ASC, receivedAt ASC` | Firestore TTL `180 days` after `processedAt` (safe ops retention). |
| **`refunds/{refundId}`** (`play_void_${tokenHash}`) | Immutable financial clawback & `adFree` revocation record | `refundId`, `orderKey`, `uid`, `purchaseTokenHash`, `voidReason`, `creditsClawedBack`, `unrecoveredCreditDeficit`, `reversalTxId`, `adFreeRevoked`, `introFlagReset`, `processedAt` | **`false`** (status mirrored to `paymentOrders`) | **`false`** | `uid ASC, processedAt DESC` | Retained **8 years** anonymized (statutory accounting + refund abuse tracking). |
| **`userConsent/{uid}`** (`uid`) | Server-stamped DPDP & Play privacy/AI/ads consent | `uid`, `termsVersion`, `privacyPolicyVersion`, `aiProcessingConsent`, `adsConsent`, `latestRecordedAt`, `consentLog[]` (capped last `20` changes) | Owner (`get` only) | **`false`** | None | Retained anonymized (`DEL_${uidHash}`) or `3 years` post-deletion consent proof (DPDP audit evidence without email/name/phone). |
| **`securityAuditEvents/{eventId}`** (`autoId`) | Security monitoring & compliance audit trail | `eventId`, `category`, `severity` (`INFO\|WARN\|HIGH\|CRITICAL`), `actorUidHash`, `summary`, `metadata` (zero PII), `createdAt` | **`false`** (Admin `owner` callable only) | **`false`** | `severity ASC, createdAt DESC`; `category ASC, createdAt DESC` | Firestore TTL `365 days` (`CRITICAL` security alerts archived/retained `3 years`). |
| **`identityClaimTombstones/{versionedHmac}`** (`v1:em:<hmac>`) | Anti-farming lock surviving reinstall & deletion | `hmacHash`, `claimType` (`EMAIL\|PHONE\|FB\|DEVICE`), `pepperVersion` (`1`), `welcomeGranted`, `distinctAccountsCount`, `policyScansUsed`, `cardComparesUsed`, `pdfExportsUsed`, `createdAt`, `updatedAt` | **`false`** | **`false`** | None (`O(1)` multi-get inside `bootstrapAndClaimWelcome`) | Zero raw email/phone/UID stored. Retained indefinitely (`200 bytes/doc`) to prevent infinite welcome/free-scan deletion cycling. |

---

## 5. Credit Transaction State Machine & Distributed Failure Handling

### 5.1 Two Patterns by Execution Trust Boundary

1. **Pattern A — Server-Executed Operations (`AI Chat`, `Inline Ask AI`, `Loan/Card MITC Doc Scan`):**
   ```text
   [IDLE]
     │  Client sends clientRequestId (UUID) to aiChatGateway / aiLoanScanGateway
     ▼
   [Tx 1: RESERVE] ── creditAccounts.availableBalance >= cost
     │                creditHolds/{holdId} created (status=ACTIVE, expiresAt=+5m)
     │                creditAccounts.reservedCredits += cost
     ▼
   [EXTERNAL GEMINI EXECUTION] (Bounded 55s timeout inside Function)
     ├─── Valid AI response returned ──► [Tx 2A: COMMIT]
     │                                     - creditHolds/{holdId}.status = COMMITTED
     │                                     - creditAccounts.reservedCredits -= cost
     │                                     - buckets drained: promo -> welcome -> referral -> purchased
     │                                     - Immutable creditTransactions/debit_{holdId} written!
     │
     ├─── Gemini error / 429 / non-loan doc ──► [Tx 2B: RELEASE]
     │                                            - creditHolds/{holdId}.status = RELEASED
     │                                            - creditAccounts.reservedCredits -= cost (0 net debit)
     │
     └─── Function crashes / times out before Tx 2 ──► [Scheduled Reaper (>5m)]
                                                         - creditHolds/{holdId}.status = EXPIRED
                                                         - creditAccounts.reservedCredits -= cost (0 net debit)
   ```

2. **Pattern B — Client-Rendered Metered Operations (`6th+ PDF Export`, `6th+ Premium Calc`, `3rd+ Card Compare`):**
   - **Why NO `HOLD/RELEASE` for local renders:** Local PDF generation (`PdfGenerator.kt`) and local card comparisons happen offline on-device. Allowing the client to request a `RELEASE` after receiving unlock authorization would let a tampered client generate unlimited PDFs/compares for free.
   - Instead, client calls atomic **`consumeFeatureOrCredits(feature, clientRequestId, contextHash)`**:
     - Checks free allowance first (`remaining > 0`), else deducts credits atomically in **one** transaction, writes immutable `creditTransactions/{idempotencyKey}` (and `unlockedCardSets/{sigHash}` for `CARD_COMPARE`), and returns a signed/server-recorded unlock receipt. Re-sharing the same saved report/card set uses cached local/server state at `0` cost.

### 5.2 Distributed Failure Behavior Matrix

| Failure Scenario | Exact System Behavior | Balance & Consistency Guarantee |
|---|---|---|
| **1. AI request times out (`> 55s`)** | Cloud Function catches `AbortError` before its `60s` execution cap, runs `[Tx 2B: RELEASE]`, clears `reservedCredits`, returns `DEADLINE_EXCEEDED` (`retryable: true`). | **`0` credits lost.** |
| **2. User closes app mid-AI request** | Android cancels HTTP socket; Cloud Function continues if Gemini already responded (commits cleanly so result isn't stolen, OR client fetches last response/re-queries), or aborts and releases. Any orphan hold expires at `+5 min`. | **Never loses credits permanently; prevents free-AI abort exploit.** |
| **3. Cloud Function crashes (OOM / SIGKILL) mid-flight** | `Tx 1 (RESERVE)` committed `creditHolds/{holdId}` with `expiresAt = now + 5m`. Within `<= 10 min`, `reapExpiredCreditHolds` finds `status == ACTIVE && expiresAt < now` and atomically executes `RELEASE`. | **`availableBalance` restored automatically.** |
| **4. Duplicate request arrives (network retry / double tap)** | Client sends same `clientRequestId`. `Tx 1` checks `creditHolds/{holdId}` (or `creditTransactions/{txId}`). If already `COMMITTED`, returns cached response/status (`idempotent: true`). If `ACTIVE`, returns `409 IN_FLIGHT_TRY_AGAIN` without double-charging. | **Strictly at-most-once deduction.** |
| **5. Reservation succeeds, Gemini succeeds, `Tx 2A (COMMIT)` fails transiently** | Cloud Function retries `Tx 2A` up to `3` times with `100ms–500ms` exponential backoff inside the function. If Firestore remains unreachable, `reapExpiredCreditHolds` releases hold safely (fail-open toward user, logged as `WARN` in `SecurityAuditEvents`). | **No stuck `reservedCredits`; balance never goes negative.** |
| **6. Google Play payment succeeds, response to Android app is lost** | Android `BillingClient.queryPurchasesAsync()` on next launch detects unconsumed `PURCHASED` token and replays `verifyAndConsumePlayPurchase` **AND** Google Play Pub/Sub RTDN triggers `handlePlayRtdn` asynchronously in the background using `accountHashes/{obfuscatedAccountId}` -> `uid`. First finisher writes `purchaseTokens/{tokenHash}` + `+500` credits; second returns idempotent `OK`. | **Zero lost purchases; zero double grants.** |

---

## 6. Google Play Billing Verification Flow (Cashfree Excluded for Android v1.0)

```text
Android (PBL 8/9)                 Backend (asia-south1)                   Google Play API / PubSub
─────────────────                 ─────────────────────                   ────────────────────────
1. getWalletSummary() ──────────► Returns eligible SKU:
   (App Check + Auth)               • ₹79 nexzy_credits_500_intro (0 packs)
                                    • ₹49 nexzy_credits_500_repeat (>=1 non-refunded)
                                    + obfuscatedAccountId (HMAC of uid)
2. launchBillingFlow(sku,
   obfuscatedAccountId)
3. User pays (UPI/Card)
   ├── If PENDING (UPI) ────────► Show "Verifying Payment..." (0 credits!)
   │                                                                      4. UPI clears offline:
   │                              handlePlayRtdn (onMessagePublished) ◄────── Play Pub/Sub RTDN
   │                                │ Lookup uid via accountHashes/{hmac}
   └── If PURCHASED ────────────► verifyAndConsumePlayPurchase
                                    │
                                    ▼
                                  Verify token via Play Developer API ───► purchases.products.getv2
                                  • packageName == com.aistudio.nexzymoney.vpxqra
                                  • purchaseState == 0 (PURCHASED, NOT 4 PENDING)
                                  • obfuscatedExternalAccountId check
                                    │
                                    ▼
                                  Firestore runTransaction():
                                  • Lock purchaseTokens/{sha256(token)}
                                    - Exists + same uid → return IDEMPOTENT OK
                                    - Exists + diff uid → 409 + SECURITY_AUDIT(TOKEN_REPLAY)
                                  • Validate SKU eligibility (intro vs repeat)
                                  • Create paymentOrders + creditTransactions/play_grant_{hash}
                                  • creditAccounts.purchasedBalance += 500, adFreeStatus = true
                                    │
                                    ▼
                                  Call Play purchases.products.consume ──► Marks consumed on Play
                                  (or acknowledge + consumeAsync fallback)
```

- **Refund & Chargeback Handling:** Both `handlePlayRtdn` (`VOIDED_PURCHASE_NOTIFICATION` / `ONE_TIME_PRODUCT_CANCELED`) and daily `reconcileVoidedPurchases` (`purchases.voidedpurchases.list`) execute an idempotent transaction keying `refunds/play_void_${tokenHash}`:
  - Deducts up to `500` credits from `purchasedBalance` (floor `0`, recording `unrecoveredCreditDeficit` cleanly if already spent; never corrupts `availableBalance` into unguarded negative crashes, and blocks repeat `₹49` discount until deficit/eligibility resolves per `D-01`).
  - Sets `completedPaidPacksCount -= 1`, revokes `adFreeStatus` if count hits `0`, resets `introPackPurchased` if pack #1 voided, and flags `refundAbuseFlag = true` when `refundCount >= 2`.
- **Cashfree Separation:** Cashfree remains **completely excluded** from Android v1.0 (`PROMPT_9A §9.4`). Any future `nexzy.online` web checkout or B2B sponsor invoicing will live in isolated future modules without touching Android `billing-ktx` or `purchaseTokens`.

---

## 7. Account Deletion & DPDP Compliance Audit

India's **Digital Personal Data Protection (DPDP) Act, 2023 & Rules** distinguishes **Personal Data** (must be erased upon withdrawal/request unless retention is legally mandated) from **Statutory / Non-Personal Audit Records** (tax invoices and anonymized anti-fraud primitives).

### 7.1 Mandatory Data Classification Matrix

| Data Category | Examples | DPDP Action on Deletion | Legal / Security Basis |
|---|---|---|---|
| **Personal Identifiers & Auth** | Firebase Auth account, `users/{uid}` (`email`, `displayName`), `accountHashes/{hmacUid}`, FCM tokens (if added), Google Credential Manager state | **PERMANENTLY DELETED** immediately in `deleteUserAccountData` | Erasure of personal data upon user request (DPDP §12). |
| **User Financial Workspace** | Firestore `/users/{uid}/savingsGoals/*`, `currencyConversions/*`, `reminders/*`, `creditAccounts/{uid}`, `unlockedCardSets/*`, plus local Room & `SharedPreferences` (`financial_sync_meta` included) | **PERMANENTLY DELETED** across Firestore and local Android storage | Personal financial preferences/records with no statutory retention mandate. |
| **Tax, Billing & Ledger Audit** | `paymentOrders` (Play `orderId`, INR gross, `18%` GST, Play fee), `refunds`, `creditTransactions` (only for paid accounts) | **ANONYMIZED & RETAINED (`8 years`)** (`uid` replaced with `DEL_${sha256(uid + pepper).slice(0,16)}`; zero name/email/phone) | Mandatory Indian GST & accounting record retention (CGST Act §36) + Play financial reconciliation. |
| **Consent Proof** | `userConsent/{uid}` (`termsVersion`, `privacyPolicyVersion`, timestamps) | **ANONYMIZED & RETAINED (`3 years`)** under `DEL_${hash}` | Burden of proof that valid consent existed prior to processing (DPDP §6). |
| **Anti-Farming Tombstones** | `identityClaimTombstones/{versionedHmac}` (`v1:em:<hmac>`, `welcomeGranted`, `policyScansUsed`, etc.) | **RETAINED (Irreversible HMAC, zero PII)** | Legitimate fraud/abuse prevention using irreversible keyed cryptographic digest (cannot reconstruct email/phone/UID). |
| **Logs & Backups** | Cloud Logging (`30 days`) & Firestore PITR (`7 days`) | **ZERO PII WRITTEN TO LOGS** (`uidHash` only); encrypted backups auto-expire within **`<= 30 days`** | Technical impossibility of deleting individual immutable backup blocks immediately; **must be explicitly disclosed in Privacy Policy deletion SLA**. |

### 7.2 Operational Rules for Deletion, Key Rotation & Repeated Requests
1. **Fresh Reauthentication First:** `deleteUserAccountData` checks `context.auth.token.auth_time` (`<= 300s`). Rejects stale sessions *before* deleting any document—eliminating `AccountDeletionManager.kt`'s current partial-wipe bug.
2. **Client Direct Delete Lock:** Once backend deletion launches, `firestore.rules` sets `allow delete: if false;` on `/users/{uid}` so no client can bypass tombstone/audit recording.
3. **HMAC Secret Storage & Rotation:** Store `TOMBSTONE_HMAC_PEPPER_V1` in Secret Manager. On annual or emergency rotation (`V1 -> V2`), mount both `CURRENT` (`V2`) and `PREVIOUS` (`V1`) secrets in Cloud Functions for a transition window: `bootstrapAndClaimWelcome` checks **both** `v2:...` and `v1:...` tombstones before granting `50` credits (and lazily backfills `v2`).
4. **Idempotent Retries:** If `deleteUserAccountData` crashes after deleting Firestore docs but before `admin.auth().deleteUser(uid)`, retrying with the same still-valid Firebase ID token sees missing docs cleanly (`ignore not-found`), finishes Auth deletion, and returns `200 DELETED`.

---

## 8. Security Threat Model (12 Mandatory Scenarios)

| # | Threat | Attack Scenario | Severity | Preventive Control | Detection Mechanism | Required Test |
|---|---|---|---|---|---|---|
| **1** | **Unauthorized Credit Modification** | Attacker modifies local APK or sends Firestore SDK `.update({ purchasedBalance: 99999 })` to `creditAccounts/{uid}`. | **CRITICAL** | `firestore.rules`: `allow write: if false` on `creditAccounts` & `creditTransactions`; zero client balance authority. | Firestore Rules denial metrics + client anomaly logging. | `firestore.test.js`: Assert `PERMISSION_DENIED` on client `set`/`update`/`delete`. |
| **2** | **Account Impersonation** | Attacker passes `targetUid = victimUid` in Callable JSON body (`getWalletSummary({ uid: victim })`) or forges JWT. | **CRITICAL** | Cloud Functions **ignore** body `uid` completely and derive identity solely from verified `request.auth.uid`. | Auth signature verification by Firebase Admin/Functions runtime. | Functions test: Spoofed payload `uid` cannot read/mutate victim wallet. |
| **3** | **Replay Attacks** | Attacker captures valid `reserveCreditOrAllowance` or `bootstrapAndClaimWelcome` request and replays it `10x` to re-claim welcome bonus or skip deductions. | **HIGH** | Deterministic `txId = idempotencyKey` (`welcome_${uid}`, `hold_${uid}_${reqId}`); transaction reads doc first and returns idempotent no-op. | `idempotencyKey` collision count; `WELCOME_DENIED_TOMBSTONE` audit events. | `idempotency.test.ts` + `welcomeTombstone.test.ts`. |
| **4** | **Duplicate Payment Processing** | Attacker replays valid `purchaseToken` twice on same account OR submits `UID_A`'s token while signed into `UID_B`. | **CRITICAL** | `purchaseTokens/{sha256(token)}` transaction lock binds token to single `boundUid`; same-UID replay returns idempotent `OK`; cross-UID returns `409`. | `SecurityAuditEvents` (`TOKEN_REPLAY`, `SEVERITY: HIGH`) + instant alert. | Play Billing test: same-UID & cross-UID replay tests. |
| **5** | **IDOR Vulnerabilities** | Authenticated `UID_A` calls `creditTransactions.doc(txB).get()`, `paymentOrders.doc(ordB).get()`, or `users/UID_B/reminders`. | **HIGH** | `firestore.rules` checks `resource.data.uid == request.auth.uid` on `get` & `list` and `isOwner(userId)` on subcollections; `paymentEvents`, `refunds`, `purchaseTokens` set `read: if false`. | Rules unit-test CI gate + denied-read Cloud Monitoring spike alert. | `firestore.test.js`: Cross-user `get` & `list` assertions across every collection. |
| **6** | **App Check Bypass Attempts** | Scripted bot calls Cloud Function URL with valid Auth token extracted from emulator/device without Play Integrity App Check token (or uses debug token in release). | **HIGH** | `enforceAppCheck: true` on every Callable; debug provider strictly isolated in `src/debug/` (`debugImplementation`); Play App Signing SHA-256 bound in Console; high-risk endpoints track Play Integrity fallback. | Cloud Monitoring `401/403` App Check failure metric + `APP_CHECK_FAIL` audit log. | Emulator/Staging test: Missing/invalid `X-Firebase-AppCheck` header rejected. |
| **7** | **Privilege Escalation** | Regular user writes `{ role: "owner", welcomeGranted: false }` into `users/{uid}` or attempts to call Admin functions. | **CRITICAL** | `users/{uid}` rules enforce strict `hasOnly(...)` allowlist excluding `role`/`status`; Admin endpoints verify Firebase Custom Claims (`token.role === 'owner'`) + Identity Platform TOTP MFA. | `SecurityAuditEvents` `ADMIN_AUTH_DENIED` alerts. | Rules test (`role` injection fails) + Callable Admin claim check test. |
| **8** | **Secret Exposure** | `TOMBSTONE_HMAC_PEPPER`, Play Service Account JSON, or Gemini keys leaked into APK (`BuildConfig`), Git history, or Cloud Logs. | **CRITICAL** | Secrets reside strictly in GCP Secret Manager (`defineSecret`); ProGuard strips `Log.v/d/i`; CI grep gate scans `app/` and `functions/src/`. | GitHub secret scanning + automated CI static grep check. | Decompiled release APK & `functions/src/` static scan (`0` secrets). |
| **9** | **Cloud Functions Abuse** | Attacker floods unauthenticated or authenticated Callables (`bootstrapAndClaimWelcome`, `recordUserConsent`) in tight loop to spike billing. | **HIGH** | App Check + Auth required; `maxInstances: 20` cap; per-UID rate limiter (`tokenBucket` / Firestore timestamp or Redis/MemoryStore not needed at v1.0—lightweight per-minute window check on consent/OTP); GCP budget alerts. | Cloud Monitoring invocation rate & latency alerts; GCP billing budgets. | Load test verifying rate-limit `429` & `maxInstances` cap. |
| **10** | **DoS & Excessive AI Usage** | User submits `60,000`-char MITC prompt (`~15k–20k` tokens) or spams `gemini-3.8-flash` (2x price in 2027) or triggers `reapExpiredCreditHolds` backlog. | **HIGH** | Enforce server-side `<= 10k` input token / `<= 8 MB` file cap, default to `gemini-3.5-flash-lite`, `maxOutputTokens` cap, strict `availableBalance >= cost` transaction check before Gemini invocation, and `<= 55s` timeout. | `telemetry_ai_costs` daily spend dashboard + token-burn alert (`> threshold`). | AI Gateway unit/integration test: oversized payload rejected with `0` credits lost. |
| **11** | **Cross-User Data Access via Queries** | Attacker queries `creditTransactions` without `.where("uid", "==", myUid)` expecting list leak. | **HIGH** | Firestore rules enforce `resource.data.uid == request.auth.uid` on `list` — Firestore automatically rejects any query that does not filter by `uid == request.auth.uid` (`PERMISSION_DENIED`). | Rules unit tests testing unfiltered `collection("creditTransactions").get()`. | `firestore.test.js` explicitly tests unfiltered collection queries fail. |
| **12** | **Account Deletion Abuse (Welcome Farming)** | User signs up → spends `50` welcome credits + `1` free policy scan → deletes account → signs up again repeatedly. | **HIGH** | `deleteUserAccountData` writes versioned HMAC tombstones (`email`, `phone`, `fb`, `device`) before deleting PII; `bootstrapAndClaimWelcome` checks all claim hashes + `max 2` accounts/device. | `WELCOME_DENIED_TOMBSTONE` metric + anomaly alert on rapid delete/recreate device hashes. | `welcomeTombstone.test.ts` + `deletionRetention.test.ts`. |

---

## 9. Android-to-Backend API Contract & Migration Strategy

### 9.1 Compatibility Guarantees (Zero Regressions)
- **Preserved 100% Untouched:** All `45` `CalculatorType` IDs & math formulas, `6` `ExploreCategory` groups, `4` bottom tabs (`Home`, `Calculators`, `Card Compare`, `Loan Explainer`), Room `AppDatabase` v7 (`9` entities), `GoogleAuthManager` Credential Manager flow, local `History`, `SavedPlans`, `SavingsGoals`, `Reminders`, and `Favorites`.

### 9.2 Android Callable Contracts (`com.google.firebase:firebase-functions`)

All Callables require: valid **Firebase Auth ID Token** (`Authorization`) + **Firebase App Check Token** (`X-Firebase-AppCheck`) + `clientRequestId` (`UUIDv4`) on mutations.

| Callable | Request Payload (JSON) | Success Response (`200`) | Standard Error Codes (`FirebaseFunctionsException`) |
|---|---|---|---|
| **`bootstrapAndClaimWelcome`** | `{ "clientRequestId": "uuid", "deviceIntegrityDigest"?: "string", "termsAcceptedVersion"?: "2026-12-v1" }` | `{ "uid": "...", "welcomeStatus": "GRANTED\|ALREADY_CLAIMED\|DENIED_TOMBSTONE", "account": WalletSnapshotDto }` | `UNAUTHENTICATED`, `FAILED_PRECONDITION` (App Check), `INVALID_ARGUMENT` |
| **`getWalletSummary`** | `{ "includeRecentTxCount": 20 }` | `{ "account": WalletSnapshotDto, "eligiblePackSku": "nexzy_credits_500_intro\|nexzy_credits_500_repeat", "eligiblePackPriceInr": 79\|49, "recentTransactions": [...] }` | `UNAUTHENTICATED`, `FAILED_PRECONDITION`, `NOT_FOUND` |
| **`consumeFeatureOrCredits`** | `{ "clientRequestId": "uuid", "feature": "PDF_EXPORT\|PREM_CALC\|CARD_COMPARE", "contextHash": "sha256" }` *(for `CARD_COMPARE`, sorted card IDs hash)* | `{ "status": "CONSUMED\|ALREADY_UNLOCKED", "fundingSource": "ALLOWANCE\|CREDITS\|FREE_REOPEN", "creditsDeducted": 0\|10\|15, "remainingBalance": 540, "receiptToken": "id" }` | `FAILED_PRECONDITION` (`INSUFFICIENT_CREDITS` with `{ required, available, eligibleSku }`), `UNAUTHENTICATED`, `RESOURCE_EXHAUSTED` |
| **`recordUserConsent`** | `{ "clientRequestId": "uuid", "termsVersion": "2026-12-v1", "privacyPolicyVersion": "2026-12-v1", "aiProcessingConsent": true, "adsConsent": false }` | `{ "recordedAtEpochMs": 179657..., "termsVersion": "2026-12-v1" }` | `INVALID_ARGUMENT`, `UNAUTHENTICATED` |
| **`deleteUserAccountData`** | `{ "clientRequestId": "uuid", "confirmPhrase": "DELETE" }` | `{ "deleted": true, "anonymizedOrderCount": 0, "deletedTimestampMs": 179657... }` | `FAILED_PRECONDITION` (`REAUTH_REQUIRED` if `auth_time > 300s`), `UNAUTHENTICATED` |

*(Plus Phase C/D Callables built on top of this contract: `verifyAndConsumePlayPurchase`, `aiChatGateway`, `aiLoanScanGateway`.)*

### 9.3 Retry, Offline & Migration Behavior
- **Retry Behavior:** Use exponential backoff (`500ms → 1.5s → 3s`, max `2` retries) **only** on `UNAVAILABLE` / `DEADLINE_EXCEEDED` **using the exact same `clientRequestId`**. Never retry `PERMISSION_DENIED`, `INVALID_ARGUMENT`, `ALREADY_EXISTS`, or `FAILED_PRECONDITION (INSUFFICIENT_CREDITS / REAUTH_REQUIRED)`.
- **Offline Behavior:**
  - All `45` calculators (deterministic `BigDecimal`), History, Saved Plans, Savings Goals, Favorites, and EMI Reminders operate **100% offline via Room v7**.
  - Cloud-metered actions (`AI Chat`, `Loan/Card Terms Scan`, `Play Pack Purchase`, `6th+ Credit-funded PDF/CardCompare`, `Delete Cloud Account`) check connectivity and show clean non-blocking offline messages (*"Internet connection required to verify credits and run AI analysis"*) without corrupting Room state.
  - Display last synced `WalletSnapshotDto` in a local read-only cache (`DataStore`/`EncryptedSharedPreferences`) strictly for UI badge rendering offline—never trusted for authorization!
- **Migration From `AITokenManager`:**
  - During Phase 1 (backend stand-up only), Android continues using existing local behavior untouched.
  - When Phase D/F client integration enables server credits: existing signed-in users call `bootstrapAndClaimWelcome` on first launch after update, receiving **`50` server welcome credits** + fresh lifetime free allowances (`5` PDFs, `5` Premium calcs, `1` Policy scan, `2` Card compares), and `AITokenManager` local `nexzy_ai_token_prefs` is retired & cleared cleanly in `AccountDeletionManager`.

---

## 10. Firebase Emulator Testing Strategy (15 Mandatory Cases + Load Testing)

Execute all tests deterministically against Firebase Local Emulator Suite (`auth:9099`, `firestore:8085`, `functions:5001`, `pubsub:8086`) targeting named DB `ai-studio-android-nexzymon-0922ad1f-b092-445b-8157-e095bea88ad9`:

| # | Required Test Case | Test Type | Pass Condition |
|---:|---|---|---|
| **1** | **Unauthorized Firestore Writes** | Rules (`firestore.test.js`) | Client `set/update/delete` on `creditAccounts`, `creditTransactions`, `paymentOrders`, `purchaseTokens`, `paymentEvents`, `refunds`, `userConsent`, `securityAuditEvents`, `identityClaimTombstones` fails (`PERMISSION_DENIED`); unauth fails on all paths. |
| **2** | **Cross-User Data Access (IDOR)** | Rules (`firestore.test.js`) | `Alice` fails `get` & unfiltered `list` on `Bob`'s `creditAccounts`, `creditTransactions`, `paymentOrders`, `userConsent`, `reminders`, `savingsGoals`. |
| **3** | **Credit Reservation (`HOLD`)** | Integration (Functions Emulator) | Valid AI reserve creates `creditHolds/{id}` (`ACTIVE`), increments `reservedCredits`, reduces `availableBalance`, preserves `totalBalance`. |
| **4** | **Credit Commit** | Integration (Functions Emulator) | Finalizing commit transitions hold -> `COMMITTED`, decrements `reservedCredits` & buckets (`promo -> welcome -> referral -> purchased`), appends immutable `creditTransactions`. |
| **5** | **Credit Release & Reaper Expiry** | Integration + Scheduler Unit | Forced AI error triggers `RELEASE` (`0` net change); abandoned `ACTIVE` hold `> 5m` is flipped to `EXPIRED` by `reapExpiredCreditHolds` restoring `availableBalance`. |
| **6** | **Duplicate Idempotency Keys** | Integration (Functions Emulator) | Sending identical `clientRequestId` `3x` to `bootstrapAndClaimWelcome`, `consumeFeatureOrCredits`, and `recordUserConsent` executes logic once and returns identical response. |
| **7** | **Concurrent Requests (Double-Spend)** | Concurrency (`Promise.all`) | `5` parallel `45`-credit reserves against a `50`-credit wallet commit strictly **1** (`available = 5`) and reject `4` with `INSUFFICIENT_CREDITS`. |
| **8** | **Negative Balance Prevention** | Unit + Transaction Stress | Attempting debit > `availableBalance` or refunding more than `purchasedBalance` never drives `availableBalance < 0` or `totalBalance < 0` (`unrecoveredCreditDeficit` recorded separately). |
| **9** | **Payment Verification (Play Mock)** | Integration (Play API Mock) | Verified `PURCHASED` mock response grants `+500`, sets `adFreeStatus = true`, binds `purchaseTokens/{hash}`, creates `paymentOrders`; `PENDING` grants `0` credits. |
| **10** | **Duplicate Purchase Processing** | Integration + Concurrency | Replaying same `purchaseToken` on `UID_A` grants `0` extra credits (idempotent); submitting `UID_A`'s token as `UID_B` throws `409` + writes `TOKEN_REPLAY` audit event. |
| **11** | **Refund Processing (RTDN & Voided)** | Pub/Sub + Transaction Test | Simulated Play RTDN void deducts remaining purchased credits, records `refunds/{id}`, revokes `adFreeStatus` if paid pack count `== 0`, resets/flags per `D-01`. |
| **12** | **Account Deletion (Fresh Auth + Purge)** | Integration (Auth + Firestore) | Stale `auth_time > 300s` aborts with `0` deletions; fresh token erases `/users/{uid}/**`, `creditAccounts`, Auth user, anonymizes `paymentOrders`/`creditTransactions`, preserves ledger sum. |
| **13** | **HMAC Tombstone Behavior & Rotation** | Unit + Integration | Gmail dot-aliases resolve identically; deleted user recreating UID gets `welcomeStatus = DENIED_TOMBSTONE`; `V1 -> V2` pepper transition checks both versions cleanly. |
| **14** | **App Check Enforcement** | Integration / Staging | Request missing or carrying invalid App Check token is rejected (`401/403`) on every protected Callable. |
| **15** | **Function Authorization & Tampering** | Integration | Unauthenticated calls (`401`), spoofed payload `uid` targets, and non-`owner` Admin calls fail cleanly. |

- **Additional Layers:**
  - **Unit Tests (`vitest`/`node:test`):** Pure logic for `bucketAllocator`, `bucketDelta`, Gmail dot/plus normalization, GST/fee math, and Zod schemas.
  - **Load Testing (`k6` against Staging):** Validate P95 callable latency `< 400ms` at `50 RPS` burst, verify `maxInstances` caps behave gracefully, and confirm zero Firestore `ABORTED` transaction leaks under parallel wallet contention.

---

## 11. Cost & Scalability Assumptions (`₹92.50 / USD`)

### Explicit Modeling Assumptions (No Guaranteed Revenue or Costs Implied)
1. **Usage Profile per MAU/month:** `4` backend invocations/MAU (session wallet sync, feature/AI calls); `~12` Firestore reads + `~5` writes/MAU/month; `10%` of MAU active daily trigger checkpoint reconciliation (`~1` read + `0.1` write); `10%` of MAU are new signups/month (`1` extra write each).
2. **Blaze Free Tier Included Monthly:** `2M` Function invocations, `400k` GB-sec, `50k/day` Firestore reads (`~1.5M/mo`), `20k/day` writes (`~600k/mo`), `10k/day` Play Integrity checks, `6` Secret Manager versions, `50 GiB/mo` Cloud Logging ingestion.
3. **AI Inference Sensitivity (Separate Variable Line):** Assumes `70%` of AI calls default to `gemini-3.5-flash-lite` (`$0.30/$2.50` per 1M tokens) and `30%` opt-in `3.8-flash` (`$1.50/$7.50` per 1M tokens Jan 2027 rate, `<=10k` doc scan cap), blended ~`₹0.35–₹0.65` per AI-active user across welcome + paid cohorts (`3%` paid conversion). *(Phone OTP SMS costs `$0.07 / ₹6.48` per SMS in Phase B and is excluded from Phase 1 baseline unless Phone OTP activates.)*

| Scale Tier | Cloud Functions v2 + Scheduler | Firestore Named DB (Reads / Writes / Storage) | Cloud Logging + Secret Manager + Pub/Sub | Total Phase 1 Backend Infra (Excl. AI/OTP) | Illustrative Blended AI Gateway COGS (`3.5-lite` default + `3.8-flash` Pro) | Combined Estimated Operating Range |
|---|---:|---:|---:|---:|---:|---|
| **1,000 MAU** (`~4k` calls/mo) | `₹0` | `₹0` | `₹0–₹30` | **`₹0 – ₹30 / mo`** | `₹350 – ₹750 / mo` | **`₹350 – ₹780 / mo`** |
| **10,000 MAU** (`~40k` calls/mo) | `₹0–₹100` | `₹80–₹250` | `₹50–₹150` | **`₹130 – ₹500 / mo`** | `₹3,500 – ₹7,500 / mo` | **`₹3,630 – ₹8,000 / mo`** |
| **100,000 MAU** (`~400k` calls/mo) | `₹750–₹1,600` | `₹1,600–₹3,400` | `₹400–₹900` | **`₹2,750 – ₹5,900 / mo`** | `₹35,000 – ₹75,000 / mo` | **`₹37,750 – ₹80,900 / mo`** |

---

## 12. Final Readiness Verdict

> ### **VERDICT: `READY AFTER OWNER DECISIONS`**
>
> **Reasons:**
> 1. **Core Technical Direction Is Validated:** The serverless Firebase Functions v2 (`asia-south1`) + named Cloud Firestore + Identity Platform + App Check + Secret Manager + Room v7 retention architecture is cost-optimal, scales smoothly from `1k` to `100k` MAU, preserves all `45` existing offline calculators and user data, and avoids unnecessary second-stack operational overhead.
> 2. **Architecture Defects Identified in `PROMPT_9B` Are Solvable Design Revisions:** The 8 gaps caught during this review (replacing client-controlled `RELEASE` with server-only holds + single-step `consumeFeatureOrCredits`, separating mutable `creditHolds` from immutable `creditTransactions`, adding `ledgerCheckpoints`, `accountHashes` for closed-app RTDN UPI settlement, private `onMessagePublished` Pub/Sub RTDN, versioned HMAC tombstone peppers, Cloud Logging zero-PII/PITR DPDP alignment, and Android API contracts) are clean specification updates documented above and in the accompanying Roadmap—**not** fundamental incompatibilities.
> 3. **Why Not `READY FOR IMPLEMENTATION` Today:** Implementation cannot safely write business rules, entitlement constants, Blaze billing provisioning, or staging deployments until the owner signs off on the blocking commercial/compliance/infra decisions isolated in **`docs/PROMPT_9B1_OWNER_DECISIONS.md`** (`O-01` through `O-07`, including `D-01`..`D-06`, Blaze/Staging project authorization, and Play Signing SHA-256 verification).
