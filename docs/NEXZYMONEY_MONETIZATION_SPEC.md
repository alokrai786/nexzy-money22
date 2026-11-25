# NexzyMoney — Monetization Specification
**Status:** Architecture Specification (Implementation Deferred to Phases C, D, F, G, H)  
**Billing Model:** Consumable Credit Packs via Google Play Billing (`No Subscriptions`, `No App-Access Paywall`)

---

## 1. Approved Commercial Structure

1. **Core Access Rule:** NexzyMoney remains free to download and use. All **basic local deterministic financial calculators**, EMI reminders, history, saved plans, savings goals, and basic CardMatch discovery/recommendations remain **free and unlimited**.
2. **Credit Pack SKUs (`500` Credits Each):**
   | SKU ID (Google Play Product) | Eligibility | Price (INR Gross) | Credits Granted | Repeatable? |
   | :--- | :--- | :---: | :---: | :--- |
   | `nexzy_credits_500_intro` | User has `0` non-refunded completed pack purchases on canonical UID (and no refund abuse flag) | **₹79** | **500** | Once per canonical account |
   | `nexzy_credits_500_repeat` | User has `>= 1` non-refunded completed pack purchase on canonical UID | **₹49** | **500** | Yes (unlimited repeat purchases) |
3. **Explicit Prohibitions:**
   - **No monthly or annual recurring subscriptions.**
   - **No paywall blocking app launch or standard financial calculators.**
   - **Never sell Ad-Free as a standalone paid unlock SKU** unless explicitly added later; Ad-Free is earned alongside credit pack purchase (see Section 5).

---

## 2. Google Play Billing & Server Verification Architecture

### 2.1 Play Billing Library & India Compliance
- Target latest supported **Google Play Billing Library (`PBL 8.x` / `9.x`)** (`com.android.billingclient:billing-ktx`) to meet 2026 Play Console API requirements.
- **Consumable Flow (`consumeAsync` is Backend-Triggered or Post-Grant):**
  1. App fetches eligible SKU (`intro` vs `repeat`) from backend `GET /v1/billing/catalog` so eligibility cannot be spoofed client-side.
  2. Client launches `BillingClient.launchBillingFlow()` with `obfuscatedAccountId = sha256(canonicalUid + serverSalt)` and `obfuscatedProfileId = requestId`.
  3. On `PurchaseState.PURCHASED`, Android app sends `{ purchaseToken, productId, orderId }` to Cloud Function `verifyAndConsumeCreditPurchase`.
  4. Backend verifies via **Google Play Developer API (`purchases.products.get` / `purchases.productsv2.get`)**, validates `packageName`, `productId`, `purchaseState == 0`, `consumptionState`, and `obfuscatedExternalAccountId`.
  5. Inside a **single atomic Firestore transaction**:
     - Checks `purchase_records/{sha256(purchaseToken)}` does not already exist (`idempotency`).
     - Verifies SKU eligibility (`intro` vs `repeat`): if user already bought `intro` earlier on this canonical account and somehow invoked `intro` again (e.g., stale cache), grants credits cleanly and records anomaly; if user attempted `repeat` with `0` prior verified purchases (tampered client), **rejects credit grant** and flags for review without consuming until reconciled.
     - Writes `purchase_records/{tokenHash}` (`status = "GRANTED"`).
     - Increments `wallets/{uid}.purchasedBalance += 500`, `totalPacksPurchased += 1`.
     - Appends immutable `ledger_entries` record (`type = "PACK_PURCHASE"`).
     - Updates `entitlements/{uid}.adFree = true` (per approved rule `D-02`).
  6. Server returns `{ status: "GRANTED", newBalance }`, then client calls `consumeAsync(ConsumeParams)` (or backend calls `purchases.products.consume` directly so repeat purchases never stall if app dies mid-flight!).
- **Real-Time Developer Notifications (RTDN) via Cloud Pub/Sub:**
  - Handles **pending UPI/netbanking payments** (`PURCHASED` delayed settlement), **Google Play Refunds / Voided Purchases API** (`VOIDED`), and **chargebacks**.
  - **Refund Handling:** On RTDN refund/void event or scheduled `voidedpurchases.list` sweep:
    - Marks `purchase_records/{tokenHash}.status = "REFUNDED"`.
    - Deducts remaining unspent purchased credits (clamped or recorded as negative adjustment debt preventing re-purchase exploit).
    - Re-evaluates `entitlements/{uid}.adFree`: if non-refunded pack count drops to `0`, revokes `adFree` and restores `intro` eligibility check (blocking repeat `₹49` discount abuse after refunding `₹79`).
- **Restore Purchases:** Because credits are consumable (not non-consumable entitlements), unacknowledged/ungranted tokens returned by `queryPurchasesAsync(ProductType.INAPP)` on reinstall or sign-in are automatically replayed to `verifyAndConsumeCreditPurchase`; already-consumed packs remain reflected in the server `wallets/{uid}` balance synced upon sign-in.
- **India User Choice Billing Note:** Standard Google Play Billing is planned at launch (`15%` fee tier under ₹1M USD/yr program). Alternative/User Choice Billing (`4%` fee reduction) is **deferred** to avoid custom payment gateway compliance & reporting overhead (`Play` alternative billing APIs) at v1.0.

---

## 3. Credit Wallet, Ledger & Consumption Order

### 3.1 Separate Source Buckets
All user balances are stored in `wallets/{uid}` (server-write-only; client read-only) with separate tracked sub-buckets:
- `purchasedCredits` (from `₹79` / `₹49` Play purchases)
- `welcomeCredits` (one-time `50` credits after verified registration)
- `referralCredits` (pending referral programme approval, `100` per verified referral, capped at `5/month`)
- `promoBonusCredits` (owner-issued adjustments/campaigns)

### 3.2 Consumption Order & Expiry Rules
- **Consumption Priority:** `welcomeCredits` → `referralCredits` → `promoBonusCredits` → `purchasedCredits`. (Free/promotional credits drain first so users keep paid balance longest; refund clawback inspects `purchasedCredits` cleanly.)
- **Credit Expiration:**
  - `purchasedCredits`: **Never expire** while account is active (avoids consumer protection disputes in India).
  - `welcomeCredits` & `referralCredits`: Non-expiring by default (subject to account deletion or confirmed fraud clawback; optional 12-month inactivity expiry can be toggled later with disclosure).
- **Atomic Reservation–Settlement–Release Pattern (`reserve → execute → commit/refund`):**
  1. Before executing any paid AI call, PDF export (6th+), CardMatch comparison (3rd+), Policy Scan (2nd+), or Premium Calculator use (6th+), the backend checks:
     - Does user have remaining **lifetime free allowance** for that feature? If YES → reserve allowance slot (`status = "RESERVED"`).
     - Otherwise, does `totalAvailableCredits >= featureWeight`? If NO → return `INSUFFICIENT_CREDITS` with exact shortfall and upgrade CTA (`₹79` first pack or `₹49` repeat pack).
     - If YES → move `featureWeight` into `reservedCredits` inside a Firestore transaction with an `idempotencyKey`.
  2. Execute operation (AI inference / comparison / export).
  3. **Success:** Finalize debit (`RESERVED → COMMITTED`), record `usageMetadata` tokens & INR cost estimate in `telemetry_ai_costs`, decrement free allowance or credits permanently.
  4. **Technical Failure (network timeout, Gemini 5xx, malformed PDF parse error, cancelled upload):** Automatically execute `RELEASE` (`RESERVED → ROLLED_BACK`), restoring 100% of the reserved credit or free allowance slot. **Users never lose credits or lifetime free quotas on failed operations.**

---

## 4. Weighted Operation Cost Schedule & Feature Matrix

> **Note:** Exact weights below reflect **Architecture Recommendation v2 (`D-03`)** engineered so **both `₹79` first packs and `₹49` repeat packs maintain `>= 50%` contribution margin** even after Gemini `3.8-flash`'s Jan 1, 2027 2× price increase. Pending final owner sign-off in `DECISION_REGISTER.md`.

| Feature / Operation | Free Lifetime Allowance (Per Canonical Account) | Credit Weight After Free Allowance (Proposed `D-03`) | Notes & Model Routing |
| :--- | :--- | :--- | :--- |
| **39 Standard Local Calculators** | **Unlimited** | `0` (Always Free) | Local deterministic Kotlin/BigDecimal math |
| **Income Tax Calculator (`FY 2026-27`)** | **Unlimited** (unless nominated for `D-04`, not recommended) | `0` (Recommended Free) | Deterministic tax math; high daily retention & sponsor funnel |
| **5 Selected Premium Calculators** (`D-04`) | **5 lifetime free uses total** (across the 5 locked tools) | **`10` credits / use** | Exact 5 IDs awaiting owner selection (`D-04`) |
| **PDF Report Export** (6th+) | **5 lifetime free exports** | **`10` credits / export** | Idempotent per saved report snapshot; re-opening/re-sharing already exported PDF is free |
| **CardMatch Discovery & Top Match** | **Unlimited** | `0` (Always Free) | Basic 20-card scoring & recommendations always free |
| **CardMatch Side-by-Side Comparison** | **2 lifetime free comparisons** | **`15` credits / comparison** | Distinct sorted `cardIds` set (`2–3` cards). Re-viewing, rotating screen, or tapping retry on same set is free (`1` operation = `1` unique set within session/24h cache) |
| **Policy / Terms Document Scan (Loan / Credit Card MITC)** | **1 lifetime free scan** | **`75` credits / scan** (or `50` if input capped `<=8k` tokens & `lite` pre-filter) | Current `LoanCardTermsAnalyzerService` (`LOAN` / `CREDIT_CARD` only). Non-loan/non-card doc rejection (`not_a_loan_or_card_document`) MUST **refund** reservation! |
| **AI Financial Chat — Standard (`gemini-3.5-flash-lite`)** | Covered by **50 Welcome Credits** | **`5` credits / turn** | Recommended **default** model (`₹0.146/turn` trimmed → `58.7%` margin on `₹49` pack) |
| **AI Financial Chat — Deep/Pro (`gemini-3.8-flash`)** | Covered by **50 Welcome Credits** | **`45` credits / turn** | Opt-in Pro toggle (`₹1.145/turn` in 2027 → `64.0%` margin on `₹49` pack) |
| **Inline Result Analysis ("Ask AI")** | Covered by **50 Welcome Credits** | **`10` (`Lite`) / `20` (`3.8-flash`)** | Single-shot contextual analysis; switching to `Lite` default saves 72% COGS |

---

## 5. Free vs. Paid User Advertising & Ad-Free Policy

### 5.1 Free Users (AdMob Minimal Tier)
- **Permitted Placements:** Subtle adaptive banner or single native inline card ONLY on high-level browse/utility discovery screens (e.g., bottom of `Tools` directory above nav bar, `Home` feed below primary summary, or `My Money` history footer) after user consent & Privacy Policy update.
- **Strictly Prohibited Placements (Zero Tolerance):**
  - **NO** interstitial ads (launch, tab switch, or post-calculation).
  - **NO** forced or "watch ad for credits" rewarded video gates (`D-07` confirms no rewarded ads at launch unless explicitly changed).
  - **NO** AdMob ads inside calculator input forms, calculator result cards, Income Tax computation, CardMatch comparison results, Policy Document Scanner, Payment/Credit Store sheet, Account/Auth screens, or Biometric Lock screen.

### 5.2 Paid Credit Pack Buyers (`Ad-Free Entitlement`)
- Upon backend verification of a completed Google Play credit pack purchase, `entitlements/{uid}.adFree` transitions to `true`:
  - **All third-party AdMob SDK requests, banners, and native ad slots are completely suppressed** across the entire app (checked before `MobileAds.initialize()` / ad view mounting).
  - **Separate Rule for First-Party Partner Marketplace:** Paid users still retain **optional, non-intrusive access** to the curated Partner Offers / Sponsorship marketplace if they choose to open it (or inside clearly labeled contextual `"Sponsored Partner"` cards unless owner elects to hide contextual cards for paid users too — see `D-02` / `NEXZYMONEY_SPONSORSHIP_PLATFORM_SPEC.md`).
- **Pending Owner Decision (`D-02`):**
  - *Option A (Recommended):* **Lifetime AdMob-Free** upon 1st non-refunded credit pack (`₹79` or `₹49`), preserved across devices on the canonical UID unless refunded.
  - *Option B:* **Time-boxed AdMob-Free window** (e.g., `180` days per pack) or minimum cumulative spend threshold (`₹128` = `₹79 + ₹49`).

---

## 6. Referral Programme Specification (Pending Final Approval `D-05`)

- **Approved Mechanics:** `100` referral credits per verified successful referral; maximum **`5` rewarded referrals per user per calendar month (`500` credits/month cap)** in `Asia/Kolkata` (`IST`).
- **Qualification Trigger (`D-05` Decision Needed):**
  - *Recommended Qualification:* Referred user installs via **Google Play Install Referrer** (`utm_content=refCode` or deferred link) or enters referral code within 24h of first install, completes **verified Google/Phone/Facebook login** (`accountAge >= 24h` OR completes `>= 2` calculator/tool actions AND device fingerprint is unique), OR completes first paid pack. **Wait-for-verified-login + unique-device-attestation** prevents referral farming bots while rewarding organic sharing.
- **Anti-Abuse Controls:**
  - Self-referral block (same canonical UID, Google sub, phone number, Facebook ID, or Play Integrity hardware token).
  - Per-device install cap (`1` referral claim per Android device / App Instance ID).
  - Separate `referralCredits` bucket with server-side monthly counter `referrals/{uid}/months/{YYYY-MM}` (`count <= 5`).
  - Owner Admin Panel pause/freeze toggle & anomaly velocity alert (`>3` referrals from same subnet/ASN in 1 hour).
