# NexzyMoney — Prompt 9B.1: Owner Decisions Register for Backend Implementation

**Document Date:** December 6, 2026  
**Prerequisite Review:** `docs/PROMPT_9B1_BACKEND_ARCHITECTURE_REVIEW.md`  
**Scope:** Strictly genuine **commercial, legal, compliance, and GCP billing/project** decisions requiring explicit owner approval. Routine engineering choices (named DB helper, `creditHolds` separation, `ledgerCheckpoints`, private Pub/Sub trigger, Zod validation, Cloud Logging scrubbing) have been decided safely by the architecture team and are **not** pushed onto the owner.

---

## Summary: Which Decisions Block Implementation?

| Status | Decision IDs | Impact |
|---|---|---|
| **HARD BLOCKER (Cannot start Phase 1 coding/deploy)** | **`O-01`, `O-02`, `O-03`, `O-04`, `O-05`** | Required to provision Blaze billing/staging, set Play App Check SHA-256, and lock server ledger/entitlement constants (`D-01`–`D-04`, `D-06`). |
| **CAN PROCEED IN PARALLEL (Blocks Phase 2 / Go-Live)** | **`O-06`, `O-07`, `O-08`** | Needed before Play Store billing release, multi-provider OTP launch, and AdMob/Sponsorship activation (`D-05`, `D-07`, `D-08`, `D-09`, `D-10`, `D-11`). |

---

## Hard-Blocking Owner Decisions (Required Before Phase 1 Implementation)

### `O-01` — Authorize Firebase Blaze Plan, GCP Budget Alerts & Separate Staging Project (`nexzymoney-staging`)
- **What Must Be Decided:** Confirm upgrade/use of **Firebase Blaze (pay-as-you-go)** on `gen-lang-client-0264727022`, approve automated GCP billing alert thresholds (`₹500 / ₹2,000 / ₹5,000`), and authorize creating a separate staging Firebase project (`nexzymoney-staging`, `asia-south1`).
- **Alternatives:**
  - *Option A (Recommended):* Create `nexzymoney-staging` + enable Blaze with hard budget alerts (`₹500 / ₹2,000 / ₹5,000`) and `maxInstances = 20` caps.
  - *Option B:* Deploy directly to production `gen-lang-client-0264727022` without staging.
- **Consequences:** Cloud Functions v2, Secret Manager, and Pub/Sub **cannot be deployed on Spark (free) tier**. Deploying without staging risks corrupting live production data/rules during testing.
- **Can Development Proceed Without It?** **Partially locally in Emulator only**; **NO staging or production deployment can occur** without this approval.

### `O-02` — Register Google Play App Signing SHA-256 & Confirm Play Console Enrollment (`15%` Service Fee Tier)
- **What Must Be Decided:** Confirm access to **Google Play Console** (`com.aistudio.nexzymoney.vpxqra`) to: (a) copy the Play App Signing **SHA-256** certificate into Firebase App Check (Play Integrity), (b) verify **15% Service Fee Tier** (`<$1M/yr`) enrollment, and (c) grant Play Developer API link permissions for backend receipt/voided-purchase verification.
- **Alternatives:**
  - *Option A (Recommended):* Enroll in 15% tier + register Play App Signing SHA-256 in Firebase App Check before production enforcement.
  - *Option B:* Delay App Check release enforcement (rely on debug/reCAPTCHA fallback).
- **Consequences:** Without the real Play App Signing SHA-256 registered in Firebase App Check, `enforceAppCheck: true` will **reject every real Play Store user (`401/403`)** on release! Without 15% Play tier enrollment, Google Play charges **`30%` instead of `15%`**, cutting `₹49` repeat pack net revenue from `₹35.30` down to **`₹29.07`**.
- **Can Development Proceed Without It?** Phase 1 emulator code can be written, **but staging/release App Check and Billing verification are blocked**.

### `O-03` (`DECISION_REGISTER D-03`) — Weighted AI Credit Cost Schedule for `₹49` Repeat Pack Margin Safety
- **What Must Be Decided:** Approve the server credit deduction table stored in `creditAccountRepo` constants. As verified in `docs/CREDIT_UNIT_ECONOMICS.md`, Gemini `3.8-flash` doubles in price on Jan 1, 2027 (`$1.50 / $7.50` per 1M tokens), making the older `5 / 15 / 30 / 50` weights fail the `>= 50%` gross margin gate on `₹49` packs (`18.1%–45.9%` margin).
- **Alternatives:**
  - *Option A (Old `5 / 15 / 30 / 50`):* Fails `50%` margin on `₹49` packs once `3.8-flash` doubles; doc scans drop to `1.7%`–`50.9%` margin.
  - *Option B (Recommended):* Adopt **`5` Chat Lite (`3.5-flash-lite` default) / `10` Inline Lite / `20` Inline Pro / `45` Chat Pro (`3.8-flash`) / `75` Doc Scan (`3.8-flash`, `<=10k` tokens)** + `10` PDF Export + `15` Card Compare + `10` Premium Calc (`58.7%–83.8%` margin on `₹49` packs).
- **Consequences:** Directly sets immutable `creditTransactions` pricing constants and UI credit cost labels. Changing weights retroactively confuses early pack buyers.
- **Can Development Proceed Without It?** **NO** — Phase 1 ledger constants and Android UI disclosures depend on finalized weights.

### `O-04` (`DECISION_REGISTER D-01 & D-02`) — Refund Eligibility Rule & Ad-Free Duration Policy
- **What Must Be Decided:**
  1. **Repeat Pack Eligibility on Refund (`D-01`):** Does refunding the first `₹79` pack reset `introPackPurchased = false` (so user must pay `₹79` again, not `₹49`), and at what refund threshold (`>= 2` refunds) is repeat access/account flagged?
  2. **Ad-Free Duration (`D-02`):** Does purchasing a credit pack grant **Lifetime AdMob-Free** (`adFreeExpiresAt = null`), **180-Day AdMob-Free per pack**, or **Lifetime after 2nd pack** (`90d` on 1st)?
- **Alternatives:**
  - *Recommended (`D-01` Option A):* Refunding `₹79` resets `introPackPurchased = false` and revokes `adFreeStatus` if completed packs drops to `0`; `>= 2` refunds flags `refundAbuseFlag = true`.
  - *Recommended (`D-02` Option A vs B):* **Lifetime AdMob-Free** after 1st non-refunded pack maximizes user goodwill & pack conversion (`₹56.91` net proceeds); choose **180-day window** only if free-MAU ad impression yield is prioritized over pack conversion.
- **Consequences:** Dictates exact fields written by `creditAccounts` transaction mutations and Play Store product disclosures.
- **Can Development Proceed Without It?** **NO** — `creditAccounts.billingEntitlements` schema and refund clawback rules depend on these rules.

### `O-05` (`DECISION_REGISTER D-04 & D-06`) — Exact `5` Premium Calculator IDs & Guest Allowance Boundary
- **What Must Be Decided:**
  1. **Select Exact `5` Premium Calculators (`D-04`):** Which 5 of the 45 calculators share the `5` lifetime free uses quota (then `10` credits/use)?
  2. **Guest Mode Boundary (`D-06`):** Confirm whether `5` free PDF exports and `2` CardMatch comparisons require **verified sign-in first** (cannot be reset via `Clear App Data`) or allow `1–2` local guest previews before login. *(Welcome `50` credits & `1` Policy Scan already require verified sign-in.)*
- **Alternatives:**
  - *Recommended (`D-04`):* **`FIRE_ENGINE`, `RENT_VS_BUY`, `LOAN_SWITCH`, `RETIREMENT`, `STEP_UP_SIP`** (keeps `INCOME_TAX FY 2026-27`, `HOME_LOAN_EMI`, `SIP`, `PPF`, `GST`, and basic `CardMatch` discovery 100% free & unlimited).
  - *Recommended (`D-06` Option A):* Require verified sign-in before claiming `5` PDFs, `2` Card Comparisons, `1` Policy Scan, and `50` Welcome Credits so device wipe cannot reset lifetime limits.
- **Consequences:** Determines `creditAccounts.freeAllowances` scope and whether guest users hit sign-in before PDF/Compare actions.
- **Can Development Proceed Without It?** Phase 1 ledger scaffolding can parameterize the 5 IDs, **but `consumeFeatureOrCredits` enforcement rules and UX gating cannot finalize without it**.

---

## Non-Blocking / Phase 2 Owner Decisions (Can Be Finalized During Phase 1 Build)

### `O-06` (`DECISION_REGISTER D-08 & D-10`) — Policy Scan Launch Scope & Phone OTP Budget Cap
- **What Must Be Decided:**
  - Confirm `LoanCardTermsAnalyzer` stays strictly scoped to **Loan & Credit Card MITC** at v1.0 (`D-08` Option A; Insurance policies deferred to v1.2).
  - Confirm featuring **Google Sign-In (`₹0`)** as primary CTA with Phone OTP (`₹6.48 / SMS`) and Facebook as secondary buttons + strict `60s→120s` / `3 per 24h` OTP rate limits (`D-10` Option A).
- **Consequences:** Protects unit economics from passive Phone OTP SMS burn (`₹9.71+` CAC per SMS signup) and prevents AI scanner scope creep.
- **Can Development Proceed Without It?** **YES** for Phase 1 Backend Foundation (blocks Phase B/D/F UI polish).

### `O-07` (`DECISION_REGISTER D-07 & D-09`) — AdMob Timing, Privacy Policy Update & BFSI Sponsorship Legal Review
- **What Must Be Decided:**
  - Launch AdMob minimal browse banners at monetization launch (`D-07` Option A) or launch v1.0 AdMob-free (`Option B`) using only Credit Packs + First-Party Sponsorships.
  - Approve legal/ASCI/Google Play **India Financial Features Declaration** review before enabling any live loan/SIP/insurance sponsor offers (`D-09`), and update `nexzy.online/privacy-policy`, `nexzy.online/terms`, `MainTabsViews.kt:891` (*"no third-party advertising SDKs"*), and `AboutScreen.kt:120` (*"100% Free Forever"*), adding DPDP `<= 30 day` backup purge SLA.
- **Consequences:** Shipping AdMob or paid packs without matching Privacy Policy, `AboutScreen`, and Google Play Data Safety declarations violates Play Policy and risks app suspension.
- **Can Development Proceed Without It?** **YES** for Phase 1 Backend Foundation (hard blocker for Phase 2C Play Store submission).

### `O-08` (`DECISION_REGISTER D-05 & D-11`) — Referral Activation Timing & Admin MFA / Developer RBAC Emails
- **What Must Be Decided:**
  - Activate Referral Programme (`100` credits, max `5/mo`) post-billing stability (`Phase H`) using Play Install Referrer + `24h / >=2 sessions` anti-farm check (`D-05` Option A) vs paid-pack trigger (`Option B`).
  - Designate exact `owner` and `developer` email identities and TOTP Authenticator MFA setup for `admin.nexzy.online` (`D-11`).
- **Consequences:** Prevents self-referral farming and prevents deploying an unprotected Admin Portal.
- **Can Development Proceed Without It?** **YES** for Phase 1 Backend Foundation (blocks Phase E Admin & Phase H Referrals).

---

## Owner Sign-Off Checklist (Check to Unlock Phase 1 Implementation)

- [ ] **`O-01` Approved:** Blaze Plan + GCP Budget Alerts (`₹500 / ₹2,000 / ₹5,000`) + `nexzymoney-staging` project creation authorized.
- [ ] **`O-02` Approved:** Play Console App Signing SHA-256 verified + `15%` Play tier confirmed + Play Developer API linking authorized.
- [ ] **`O-03` (`D-03`) Approved:** Credit weights (`5 / 10 / 20 / 45 / 75` + `10/15/10`) and `3.5-flash-lite` default locked.
- [ ] **`O-04` (`D-01`, `D-02`) Approved:** Refund `introPackPurchased` reset / `>=2` abuse flag rule + Ad-Free duration (`Lifetime` vs `180d`) locked.
- [ ] **`O-05` (`D-04`, `D-06`) Approved:** Exact `5` premium calculator IDs + Guest Mode boundary for PDF/CardMatch locked.
- [ ] **Cashfree Exclusion Reconfirmed:** Excluded from Android v1.0; Google Play Billing (`₹79` / `₹49`, no subscriptions) confirmed as sole in-app Android billing rail.
