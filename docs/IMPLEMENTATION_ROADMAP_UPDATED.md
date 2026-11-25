# NexzyMoney — Updated Implementation Roadmap (`Phases A–I`)
**Baseline:** Prompt 6C Architecture Amendment (`November 24, 2026`)  
**Rule:** Phases execute sequentially by dependency; no downstream monetization phase unlocks until its upstream security, identity, and legal gates pass.

---

## Phase Overview & Critical Path

```
[Phase A: Income Tax FY26-27] ──► [Phase B: 3-Provider Identity + Welcome] ──► [Phase C: Backend Ledger + Play Verification]
                                                                                          │
    ┌─────────────────────────────────────────────────────────────────────────────────────┘
    ▼
[Phase D: Server AI Gateway + Token Metering] ──► [Phase E: Admin Panel (Owner + Dev RBAC)]
                                                              │
    ┌─────────────────────────────────────────────────────────┘
    ▼
[Phase F: Android Play Billing (₹79/₹49) + Ad-Free] ──► [Phase G: AdMob Minimal + Sponsorships]
                                                              │
    ┌─────────────────────────────────────────────────────────┘
    ▼
[Phase H: Referrals (100cr, 5/mo)] ──► [Phase I: QA, Security/Privacy Audit, Staging Release & Training Videos]
```

---

## Phase-by-Phase Execution Plan

### Phase A — Income Tax Restoration (`FY 2026-27 / AY 2027-28` Only) ✅ **[IMPLEMENTED IN WORKSPACE]**
- **Status:** Completed on disk (`IncomeTaxEngine.kt`, `IncomeTaxCalculatorView.kt`, `TaxSlabConfig.kt` schema v2, `NexzyRemoteConfig.kt`, `FinancialCalculators.calculateIncomeTax()` delegation, `FinancialRuleSeedData.kt`, `CalculatorModels.kt` `isReleaseEnabled = true`, plus `IncomeTaxEngineTest.kt` and `IncomeTaxUiAndPdfTest.kt`).
- **Remaining Check:** Keep deterministic `BigDecimal` math untouched; verify unit/UI regression tests stay green alongside Phases B–I.

### Phase B — Multi-Provider Canonical Identity, Linking & Welcome Credits (`50` Once)
- **Dependency:** Requires owner confirmation on `D-06`, `D-10`.
- **Scope:**
  - Refactor `GoogleAuthManager.kt` into `AuthRepository` supporting **Google Sign-In** (Credential Manager), **Mobile Number OTP** (`PhoneAuthProvider` + App Check + cooldown), and **Facebook Login** (`FacebookAuthProvider`).
  - Build `Profile > Linked Sign-In Methods` UI (verified email/phone badges, safe `linkWithCredential`, unlink protection, multi-provider reauthentication in `AccountDeletionManager.kt`).
  - Implement strict `FirebaseAuthUserCollisionException` **Account Conflict Modal** (Switch vs Stay — **never silently merge** wallets/records) + explicit Guest-to-Cloud migration confirmation.
  - Implement server `onAccountVerifiedWelcome` Cloud Function issuing `50` welcome credits **once per canonical UID/HMAC tombstone** + personalized welcome banner (`"Welcome, {Name}"`).
- **Gate:** Auth collision tests, Phone OTP rate-limit tests, reinstall/tombstone anti-double-claim tests, multi-provider `Delete My Data` test.

### Phase C — Backend Wallet, Ledger, Entitlements & Google Play Purchase Verification
- **Dependency:** Requires owner confirmation on `D-01`, `D-02`, `D-03`, `D-04`.
- **Scope:**
  - Provision Cloud Functions v2 (Node/TS), Play Developer API service account, Cloud Pub/Sub RTDN webhook, and Google Cloud Identity Platform upgrade.
  - Deploy strict `firestore.rules` (`wallets`, `ledger_entries`, `entitlements`, `purchase_records`, `identity_claim_tombstones` all server-write-only; `allow update, delete: if false` on `ledger_entries`).
  - Implement atomic `reserve → commit / release` Cloud Functions for: `5` PDF exports, `5` premium calc uses, `1` policy scan, `2` card comparisons (distinct `cardIds` signature), and credit deductions.
  - Implement `verifyAndConsumeCreditPurchase` (`nexzy_credits_500_intro` `₹79` vs `nexzy_credits_500_repeat` `₹49`), RTDN void/refund handler, and `adFree` entitlement sync.
- **Gate:** Concurrency double-spend test, refund clawback & `adFree` revocation test, failed-operation rollback verification (`0` allowance lost on simulated error).

### Phase D — Server-Proxied AI Gateway & Token Cost Metering
- **Dependency:** Phase C + owner confirmation on `D-03`, `D-08`.
- **Scope:**
  - Route `GeminiChatService`, `AskGeminiAnalysisDialog`, and `LoanCardTermsAnalyzerService` through authenticated + App-Checked Cloud Functions (eliminating client `AITokenManager` `SharedPreferences` bypass!).
  - Trim uncached `7,894`-char system+rules prompt, enforce `maxOutputTokens` & `<=10k`-token Doc Scan cap, default Chat/Inline to `gemini-3.5-flash-lite` (opt-in Pro `3.8-flash`), capture `usageMetadata` into `telemetry_ai_costs`.
  - Pre-check Policy Scan allowance (`"1 Free Policy Scan Left"` / credit cost) before upload; auto-refund reservation on `not_a_loan_or_card_document` or network error; keep UI strictly scoped to Loan & Credit Card MITC (`D-08`).
- **Gate:** Token cost telemetry audit against `CREDIT_UNIT_ECONOMICS.md`; zero credit loss on forced Gemini error/non-loan rejection.

### Phase E — Admin Panel (`admin.nexzy.online`) with Owner & Developer RBAC
- **Dependency:** Phase C, D + owner confirmation on `D-11`.
- **Scope:**
  - Deploy Firebase Hosting SPA (`admin.nexzy.online`) protected by **Identity Platform TOTP MFA**, **Web reCAPTCHA Enterprise App Check**, custom claims (`owner` vs `developer`), `auth_time <= 5m` guards on sensitive mutations, and append-only WORM `admin_audit_logs`.
  - Build all modules: Executive Revenue/AI/OTP Spend Dashboard, Wallet & Play Order Support, Pricing/Weight Config, Tax/Remote Config Studio, Sponsorship & GST Invoicing Portal, Referral/Abuse Monitor, Developer Ops Health Console.
- **Gate:** RBAC security penetration test verifying `developer` JWT receives `403 PERMISSION_DENIED` on credit grants, pricing writes, user financial reads, partner invoices, and Play secrets.

### Phase F — Android Play Billing UI (`₹79`/`₹49`), Wallet UI & Entitlement UX
- **Dependency:** Phase C, D.
- **Scope:**
  - Add `billing-ktx` (`PBL 8/9`), `CreditStoreSheet` dynamically displaying `₹79 First Pack (500 Credits)` or `₹49 Repeat Pack (500 Credits)`, Wallet ledger screen (Purchased / Welcome / Referral breakdown), free-quota chips (`5 PDFs`, `5 Premium`, `1 Policy Scan`, `2 Card Comparisons`, `50 Welcome Credits`), and `Restore Purchases`.
  - Wire server-verified `adFree` state to client entitlement cache (re-verified against server on launch/purchase/RTDN).
- **Gate:** Google Play License Testing internal track verification (`intro → repeat`, pending UPI purchase, refund revocation, reinstall balance persistence).

### Phase G — Conditional AdMob Minimal Tier & First-Party Sponsorship Platform
- **Dependency:** Phase E, F + **Legal/Play compliance sign-off (`D-07`, `D-09`)**.
- **Scope:**
  - Update `MainTabsViews.kt:891`, `https://nexzy.online/privacy-policy`, `https://nexzy.online/terms`, and Google Play Data Safety Form **before** shipping any Ad/Analytics/Sponsor SDK.
  - Conditional AdMob (`play-services-ads`) initialized ONLY when `!entitlements.adFree` and consent granted; strictly browse-only banners (`0` interstitials, `0` calculator/result/checkout/CardMatch/scanner ads).
  - Replace hardcoded `AffiliateRepository` (`AffiliateModels.kt`) & Toast-only `AffiliateOfferDetailSheet` (`AffiliateComponents.kt`) with Firestore `sponsorship_campaigns` across 9 verticals, server click tracking + external browser open, `"Sponsored"` badges, and zero math/CardMatch rank influence.
- **Gate:** Verify zero AdMob network calls when `adFree == true`; verify zero financial PII in sponsor redirect URLs; Play Financial Features review checklist passed.

### Phase H — Referral Programme (`100` Credits, Max `5/Month`)
- **Dependency:** Phase C, E + owner approval on `D-05`.
- **Scope:**
  - Add `com.android.installreferrer:installreferrer`, Share/Invite UI in Profile, Play Install Referrer attribution, server monthly `5/month` IST cap, unique-device Play Integrity check, and Admin Panel anomaly/kill-switch controls.
- **Gate:** Self-referral rejection, device-farm block, monthly cap (`6th` referral = `0` reward, clean message) verified in emulator + staging tests.

### Phase I — Full QA, Security Audit, Staging Sign-Off & Training Videos
- **Scope:**
  - End-to-end regression across all 45 calculators (44 existing + `INCOME_TAX FY 2026-27`), CardMatch (`2` free compares + `Sponsored` slot isolation), Policy Scan (`1` free + refund on rejection), Auth (`Google`/`Phone`/`FB` + conflict modal + DPDP deletion), Play Billing (`₹79` → `₹49` → Ad-Free), AdMob suppression, and `admin.nexzy.online` RBAC.
  - Run automated unit/Robolectric suite + Firestore rules emulator suite + Play Console pre-launch policy audit.
  - **Post-QA Deliverables (Owner & Developer Enablement):** Produce concise recorded walkthrough videos + quick-reference guides **only after QA & staging freeze** covering:
    1. *Owner Training Video:* `admin.nexzy.online` MFA login, Revenue/OTP spend monitoring, goodwill credit grants, Sponsorship campaign & GST invoice workflow, Tax Remote Config approval.
    2. *Developer Training Video:* Scoped `developer` RBAC login, Remote Config diff/staging workflow, AI Gateway latency/cost alerts, App Check & version-gate operations, audit log compliance boundaries.
