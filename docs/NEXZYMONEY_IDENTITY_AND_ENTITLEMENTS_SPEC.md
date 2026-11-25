# NexzyMoney — Identity, Welcome Bonus & Lifetime Entitlements Specification
**Status:** Architecture Specification (Implementation Deferred to Phase B & Phase C)  
**Compliance Scope:** Google Play User Data / Data Safety, DPDP Act 2023 & Rules 2025, Firebase Auth / Identity Platform

---

## 1. Multi-Provider Canonical Identity Architecture

Currently, `GoogleAuthManager.kt` supports **only Google Sign-In** via Credential Manager and explicitly excludes other providers. Under Prompt 6C, NexzyMoney must support **three first-class authentication methods** resolving to a single canonical Firebase UID (`users/{uid}`):

1. **Google Sign-In** (Jetpack `CredentialManager` — `GetSignInWithGoogleOption` / `GetGoogleIdOption`, existing pattern preserved; **zero SMS/auth transaction cost** — recommended as primary CTA).
2. **Mobile Number with SMS OTP** (`FirebaseAuth` `PhoneAuthProvider` with `+91` E.164 normalization, Play Integrity App Check token verification, SMS Retriever API / one-tap verification, `60s→120s` resend cooldown).
3. **Facebook Login** (`com.facebook.android:facebook-login` Android SDK exchanging OAuth token via `FacebookAuthProvider.getCredential(accessToken)` requesting `public_profile` and `email` scopes).

### 1.1 Provider Linking & Account Unification Rules
- **Canonical Identity Document (`users/{uid}`):**
  - `uid`: Firebase Auth UID (primary key for wallet, ledger, purchases, and lifetime allowances).
  - `linkedProviders`: Array of verified providers (`google.com`, `phone`, `facebook.com`).
  - `verifiedEmail`: Email string + `emailVerified: Boolean` (shown as verified badge in Profile when Google or Facebook provides a verified email; unverified Facebook emails require verification banner or stay marked `"Unverified"`).
  - `verifiedPhone`: Masked E.164 (`+91 ••••••1234`) + `phoneVerified: Boolean` (always `true` when verified via OTP).
  - `displayName` & `avatarUrl`: Resolved in priority order: user custom override → Google → Facebook → `"NexzyMoney User"`.
- **In-App Account Linking (`Profile > Linked Sign-In Methods`):**
  - Signed-in users can link a 2nd or 3rd provider (`firebaseUser.linkWithCredential(credential)`).
  - **Unlink Protection:** Prevent unlinking the **last remaining** sign-in method; warn if unlinking a phone number tied to recovery or MFA.
  - **Multi-Provider Reauthentication:** `AccountDeletionManager.kt` currently only reauthenticates via Google (`reauthenticateWithGoogle()`). It MUST be refactored to dispatch reauthentication matching the user's active/recent provider (`Google`, `PhoneAuthCredential` OTP, or `FacebookAuthProvider`).

### 1.2 Conflict Handling (Never Silent Merge!)
When a user signed into Account A (`uid_A`) attempts to sign in or link Credential X that **already belongs to existing Account B (`uid_B`)**:
- Firebase throws `FirebaseAuthUserCollisionException` (`ERROR_CREDENTIAL_ALREADY_IN_USE` / `ERROR_EMAIL_ALREADY_IN_USE`).
- **Strict Rule:** **NEVER silently merge wallets, credit balances, purchase histories, or financial records between `uid_A` and `uid_B`.**
- **Exact UX Flow:**
  1. Show explicit **Account Conflict Dialog**: *"This mobile number / Google / Facebook account is already linked to another NexzyMoney profile."*
  2. Offer two safe options:
     - **Option 1 — Switch to that Existing Account** (signs out current session and signs into `uid_B` cleanly).
     - **Option 2 — Stay on Current Account** (aborts linking; keeps `uid_A` untouched).
  3. **Exception — Fresh Unlinked Guest Migration:** If the user was previously in **Guest Mode** (local Room records only, `0` cloud UID) and signs into `uid_B` (or newly created `uid_A`), show an explicit confirmation prompt: *"Sync 4 saved goals and 2 plans from this device into your signed-in account?"* (`Merge Local to Cloud` vs `Keep Cloud Only`).
  4. **Never Combine Free Entitlements:** Even if an Owner resolves an exceptional manual support merge request, combined lifetime allowances take `MAX(used_A, used_B)` — never resetting used quotas or granting double welcome bonuses.

---

## 2. Welcome Experience & One-Time 50 Welcome Credits

### 2.1 Welcome Message / Banner
- Immediately after completing sign-in or new registration, display a personalized non-blocking welcome banner/sheet on `Home` & `Profile`:
  - Existing users returning: `"Welcome back, {FirstName}"` (with current credit balance chip).
  - Newly registered users granted the welcome reward: `"Welcome, {FirstName}! Your 50 free welcome credits are ready."`
  - Fallback if no display name (e.g., Phone-OTP-only new user): `"Welcome to NexzyMoney!"` + optional prompt to add display name.

### 2.2 Anti-Abuse One-Time 50 Welcome Credit Grant
- **Consolidated Rule:** **50 welcome credits ONCE per canonical account** (replaces any earlier separate 50-credit AI trial).
- **Server-Only Claim (`onAccountVerifiedWelcome` Cloud Function):**
  1. Checks `entitlements/{uid}.welcomeCreditsGranted == false`.
  2. Computes cryptographic HMAC hashes (never raw PII) of:
     - `emailHash` (if verified email present, Gmail dot-normalized for `@gmail.com` / `@googlemail.com`!)
     - `phoneHash` (E.164 normalized `+91XXXXXXXXXX`)
     - `facebookIdHash`
     - `playIntegrityDeviceBinding` / `appInstanceToken`
  3. Queries `identity_claim_tombstones/{hash}`:
     - If **any** linked identifier hash or device claim quota (`max 2 distinct accounts per physical device` to allow genuine family shared phones while blocking farming) has already claimed the welcome bonus → **Welcome sign-in succeeds cleanly, but `welcomeCredits = 0` is granted** with clear neutral copy: *"Welcome credits were already claimed on an earlier account for this identifier/device."*
     - Otherwise → atomically writes `identity_claim_tombstones`, sets `welcomeCreditsGranted = true`, credits `wallets/{uid}.welcomeCredits = 50`, and appends `ledger_entries` (`type = "WELCOME_BONUS"`).

---

## 3. Lifetime Free Allowance Tracking Schema (Survives Reinstall / Clear Data / Device Change)

All lifetime quotas live in server-authoritative `entitlements/{uid}` (read-only to client; mutated **exclusively** by Cloud Functions) AND are protected by `identity_claim_tombstones` if an account is deleted and recreated:

```json
// Collection: entitlements/{uid}
{
  "welcomeCreditsGranted": true,
  "welcomeCreditsGrantedAt": "2026-11-24T10:00:00Z",
  "adFree": false,
  "adFreeReason": null,
  "nonRefundedPacksCount": 0,

  "pdfExportsLimit": 5,
  "pdfExportsUsed": 0,
  "pdfExportsReserved": 0,

  "premiumCalcLimit": 5,
  "premiumCalcUsed": 0,
  "premiumCalcReserved": 0,

  "policyScansLimit": 1,
  "policyScansUsed": 0,
  "policyScansReserved": 0,

  "cardComparisonsLimit": 2,
  "cardComparisonsUsed": 0,
  "cardComparisonsReserved": 0,

  "updatedAt": "serverTimestamp"
}
```

### 3.1 Policy / Terms Document Scan Allowance (`1` Lifetime Free)
- **Supported Documents at Launch:** Verified in `LoanCardTermsAnalyzerService.kt` & `LoanCardTermsModels.kt`: **only `LOAN` and `CREDIT_CARD` (MITC / Schedule of Charges / Key Fact Statement)**. Insurance policies and credit-card monthly statements are **not supported** at launch and remain future scope.
- **Pre-Upload & Pre-Pay UI:**
  - Before picker/upload opens: Display badge `"1 Free Policy Scan Remaining"` (if `policyScansUsed == 0`) or `"Cost: {weight} Credits • Your Balance: {totalCredits}"` (if `>= 1`).
  - If balance insufficient: Open Credit Pack sheet (`₹79` first pack / `₹49` repeat pack) **before** wasting user time uploading files.
- **Technical Failure & Rejection Protection:**
  - `RESERVE` occurs after client validates file size (`<= 8 MB`, max 3 files, valid PDF/image MIME) and uploads/submits to backend proxy.
  - If Gemini returns `not_a_loan_or_card_document`, network times out, file is corrupted/unreadable, or output JSON validation fails → backend **auto-releases** the reservation (`policyScansReserved -= 1` or credits returned). Only a verified valid `LOAN`/`CREDIT_CARD` structured analysis commits `policyScansUsed += 1`.

### 3.2 Credit Card Comparison Allowance (`2` Lifetime Free)
- **What Counts as One (1) Comparison Operation:**
  - A comparison of a **distinct sorted set of `2` or `3` credit card IDs** (`comparisonSignature = sha256(uid + ":" + sortedCardIds.join("|"))`), initiated when the user enters/confirms comparison view for that card set.
- **What Does NOT Consume an Extra Allowance or Credit:**
  - Opening basic **CardMatch discovery, quiz, eligibility scoring, and top recommended cards** (always **100% free**).
  - Re-opening an already unlocked `comparisonSignature` stored under `users/{uid}/unlocked_comparisons/{sigHash}` (persisted across tabs, device rotations, app restarts, and reinstalls!).
  - Rapid double-taps on `"Compare"` (client button debounce + server `idempotencyKey`), network retries, or toggling metric filters within an already-unlocked comparison.
- **UI State:** Display `"2 Free Comparisons Left"` → `"1 Free Comparison Left"` → `"15 Credits per New Comparison"` directly above the Compare CTA.

### 3.3 Guest Mode Policy on Metered / Cloud Features
- **Local Free Calculators & Basic CardMatch:** Available immediately in Guest Mode without sign-in.
- **Cloud-Protected Entitlements (50 Welcome Credits, AI Chat/Analysis, Policy Scan, 6th+ PDF Export, 3rd+ Card Comparison, Play Purchases, Referrals):** Require verified sign-in (Google / Phone OTP / Facebook).
  - *Why:* Guest-only local allowances can be infinitely reset by clearing app storage or reinstalling, directly violating Prompt 6B/6C anti-reset rules.
  - *Guest PDF & CardMatch Preview (`D-06` Pending Confirmation):* Recommend requiring sign-in for Welcome Credits, Policy Scans, and Paid/Quota-tracked operations so `pdfExportsUsed <= 5` and `cardComparisonsUsed <= 2` cannot be bypassed via `Clear App Data`.

---

## 4. Account Deletion, DPDP Act 2023 Compliance & Phone OTP Security

1. **Server-Side Deletion (`deleteUserAccountAndData` Cloud Function):**
   - Replaces direct client deletion of Firestore docs in `AccountDeletionManager.kt`.
   - Requires fresh auth (`auth_time` within **5 minutes**) across whichever provider the user used (Google / Phone OTP / Facebook).
   - **PII Erasure (DPDP Compliance):** Permanently deletes `users/{uid}` profile, `savingsGoals`, `currencyConversions`, `reminders`, `unlocked_comparisons`, uploaded document artifacts, and Firebase Auth record; triggers local Room + SharedPrefs wipe via `AccountDeletionManager.deleteAllLocalData()`.
   - **Financial & Fraud Ledger Retention (Statutory Exception):**
     - `purchase_records` and GST accounting references are **anonymized** (`uid` scrubbed to salted one-way token, retaining only tax/Play order ID required for Indian GST/tax statutory audit).
     - `identity_claim_tombstones/{hmacHash}` retains **only an irreversible cryptographic HMAC** (`hmac_sha256(normalizedIdentifier, serverPepper)` + `{ welcomeGranted: true, policyScansUsed: 1, cardComparisonsUsed: 2, pdfExportsUsed: 5 }`) — **zero plaintext email, phone, or name** — preventing delete-and-recreate infinite free credit/scan farming while honoring DPDP erasure of personal data.
2. **Phone OTP SMS Cost & Abuse Controls (`~$0.07` / `₹6.48` per SMS in India):**
   - Mandatory **Play Integrity App Check** verification before Firebase dispatches SMS.
   - Resend cooldown escalation (`60s` → `120s` → `300s`), max `3` OTP sends per phone number per `24h`, max `5` sends per IP/device per `24h`.
   - Maintain long-lived Firebase Auth refresh tokens (avoid unnecessary sign-outs).
3. **Play Store Data Safety & In-App Privacy Policy Alignment:**
   - Update `MainTabsViews.kt:891` and `https://nexzy.online/privacy-policy` before release to disclose: Phone/Google/Facebook auth identifiers, Play Billing purchase tokens, conditional AdMob advertising IDs (free users only), first-party sponsorship click telemetry (pseudonymous campaign metrics, zero PII shared with sponsors), and Firebase Analytics/App Check.
