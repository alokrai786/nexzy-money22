# NexzyMoney — Prompt 6C Architecture Amendment Report
**Document Status:** Audit & Architecture Amendment Specification (Read-Only Engineering Phase — No Production Code Modified)  
**Date:** November 24, 2026  
**Project:** NexzyMoney Android Application (`com.aistudio.nexzymoney.vpxqra`, `versionName = "1.0.0"`)  
**Admin Control Plane:** `admin.nexzy.online`  
**Baseline:** Prompt 5A (AI Cost Audit) + Prompt 6 (Admin Blueprint) + Prompt 6A (Security & Play Billing Corrections) + Prompt 6B (Free Entitlements Amendment)

---

## 1. Executive Summary

This report consolidates the audited state of the NexzyMoney Android codebase as of November 24, 2026 and defines the amended target architecture incorporating all owner-confirmed commercial, identity, advertising, sponsorship, tax, and governance decisions under **Prompt 6C**.

### Key Architectural Amendments Over Prompts 5A / 6 / 6A / 6B
1. **Two-Tier Consumable Credit Pricing:**
   - **First credit pack purchase:** `₹79` for `500` credits (`credits_pack_500_intro`).
   - **Second and all subsequent credit pack purchases:** `₹49` for `500` credits (`credits_pack_500_repeat`).
   - Repeat purchases allowed; **no monthly or annual subscriptions**; **no app-access paywall**; settled via **Google Play Billing**.
2. **Consolidated Welcome Reward (Replaces Earlier Trial Proposal):**
   - Verified registered users receive **50 free welcome credits ONCE per canonical NexzyMoney account** plus a personalized welcome notification/banner (`"Welcome, {Name}"`).
   - **Supersedes & replaces** the earlier separate *"50 AI trial credits"* proposal — total initial AI credit grant is strictly **50 credits**, not `50 + 50 = 100`.
3. **Multi-Provider Canonical Identity (`Google` + `Mobile OTP` + `Facebook`):**
   - Expands `GoogleAuthManager` (currently Google Sign-In only) into a unified `AuthCoordinator` supporting **Google Sign-In**, **Mobile Number with SMS OTP**, and **Facebook Login**, with provider linking, conflict protection (never silently merging wallets or financial records), guest-to-registered migration, and canonical `users/{uid}` entitlement tracking.
4. **Ad-Free Entitlement Policy on Credit Pack Purchase:**
   - Free users see strictly minimal, non-disruptive **AdMob** placements (banners/native cards only on safe browse screens; zero interstitials, zero forced rewarded ads, zero ads on calculation input/result/checkout/account/CardMatch/document-scan views).
   - **Successfully purchasing a credit pack removes all third-party AdMob ads** for that account via server-verified `adFreeEntitlement`.
   - **Critical Unresolved Commercial Decision:** Whether a single non-refunded `₹79`/`₹49` pack unlocks **permanent lifetime ad-free** vs a **time-boxed / minimum-spend ad-free window** (`D-02` in `DECISION_REGISTER.md`).
5. **First-Party Contextual Sponsorship & Partnership Platform (`admin.nexzy.online`):**
   - Elevates the existing static placeholder `AffiliateModels.kt` / `AffiliateComponents.kt` into a backend-driven, separately governed sponsorship platform covering **GST, Income Tax, CardMatch, Home Loan, Personal Loan, SIP, Insurance, Retirement, and Business Loan** partners, with CPC/CPM/fixed-fee campaign accounting, GST invoicing, strict `"Sponsored"` labeling, **zero interference** in calculator math or CardMatch rankings, and **Play Financial Features / DPDP / ASCI / SEBI / RBI / IRDAI compliance gates**.
6. **Admin RBAC (`Owner` + `Developer` Roles) on `admin.nexzy.online`:**
   - Adds a scoped **`developer` role** for technical operations (Remote Config feature flags, App Check telemetry, non-PII error/latency diagnostics, schema/version health, test harnesses) while strictly blocking developers from private user calculations, uploaded documents, auth/Play Billing secrets, revenue ledgers, sponsorship pricing, and owner-only credit grants.
7. **Income Tax Launch Scope Tightened (`FY 2026-27 / AY 2027-28` Only):**
   - At v1.0 launch, Income Tax calculator restoration targets **only the current applicable tax year (`FY 2026-27 / AY 2027-28`)** on a versioned schema ready for future years (no historical multi-year UI expansion unless explicitly approved).

---

## 2. Verified Current Repository State vs. Target Architecture

Every item below was directly verified by inspecting source files in `/app`.

| Capability / Surface | Current Status in Repo | Verified Evidence in Codebase | Target State (Post-Prompt 6C) |
| :--- | :--- | :--- | :--- |
| **Core Calculators & Tools** | **Already Implemented** (`45` registered, `45` enabled) | `CalculatorModels.kt`: `32` grid + `13` non-grid enabled (`INCOME_TAX` now enabled with `isReleaseEnabled = true`). | Keep all 45 tools preserved; gate 5 selected premium tools behind the 5-lifetime-free allowance (`D-04`). |
| **Income Tax Engine (`FY 2026-27`)** | **Already Implemented (Phase A Landed)** | `IncomeTaxEngine.kt` (BigDecimal `FY 2026-27 / AY 2027-28`), `IncomeTaxCalculatorView.kt`, `TaxSlabConfig.kt` (`SCHEMA_VERSION = 2`), `FinancialCalculators.calculateIncomeTax()` delegating to `IncomeTaxEngine`, plus `IncomeTaxEngineTest.kt` / `IncomeTaxUiAndPdfTest.kt`. | Complete; preserve deterministic `BigDecimal` math and Remote Config `FY 2026-27` validation; only add clearly labeled `"Sponsored"` tax-partner slot in Phase G. |
| **CardMatch & Comparison** | **Already Implemented (Unmetered)** | `IndianCreditCardRepository.kt` (20 local cards), `CardMatchScreen.kt`, `CardMatchCompareView.kt` (2–3 cards). | Discovery/recommendation stays **free & unlimited**; **first 2 distinct comparisons free lifetime**, 3rd+ consumes credits (`15 cr` recommended). |
| **PDF Exports** | **Already Implemented (Unmetered)** | Local PDF export & share in `MainActivity` / result sheets via `FileProvider`. | **5 lifetime free PDF exports** per canonical account; 6th+ consumes credits (`10 cr`). |
| **AI Chat & Inline Analysis** | **Already Implemented (Client-Only Meter)** | `GeminiChatService.kt` (`gemini-3.8-flash` default, `gemini-3.5-flash-lite` toggle; `7,894` chars uncached sys prompt; no `maxOutputTokens`); `AskGeminiAnalysisDialog.kt`; `AITokenManager.kt` (`SharedPreferences` `3/day` + WhatsApp bonus). | Server-proxied Cloud Function AI gateway with **server-authoritative credit debit**, `3.5-flash-lite` default / `3.8-flash` Pro, prompt trimming/caching, `maxOutputTokens` & `usageMetadata` logging. |
| **Policy / Terms Doc Scan** | **Partially Implemented (Unmetered, Loan/Card Only)** | `LoanCardTermsAnalyzerService.kt` (`gemini-3.8-flash`, 3 files / 15MB or 60k chars, bypasses `AITokenManager`). `LoanCardTermsModels.kt` supports **only `LOAN` and `CREDIT_CARD` MITC** (rejects others as `not_a_loan_or_card_document`). | **1 lifetime free scan** per canonical account; 2nd+ consumes weighted credits (`75 cr` recommended for `₹49` margin safety). Loan & Credit Card MITC at launch; **Insurance policies remain future scope** unless prompt/validator expanded. |
| **Authentication** | **Partially Implemented (Google Only)** | `GoogleAuthManager.kt` uses Credential Manager + `GoogleAuthProvider`; explicitly has **no Phone OTP, no Facebook Login, no `linkWithCredential`**. | Canonical UID supporting **Google Sign-In**, **Mobile Number OTP**, and **Facebook Login**, safe linking, conflict modal, guest migration, welcome message + 50 credits once. |
| **Account & Data Deletion** | **Already Implemented (Client-Side Only)** | `AccountDeletionManager.kt` clears 7 Room tables, 7 SharedPrefs, cache PDFs, `/users/{uid}` subcollections + Auth user (`4-min` freshness). | Must migrate cloud deletion to a **server Cloud Function** so PII is wiped while hashed anti-abuse tombstones (`entitlementTombstones`) prevent infinite 50-credit / free-quota farming across delete-and-recreate loops. |
| **Google Play Billing** | **Missing** | Absent from `app/build.gradle.kts` (`billing-ktx` not present). | Play Billing Library (latest supported PBL 8/9), `credits_pack_500_intro` (`₹79`) & `credits_pack_500_repeat` (`₹49`), server verification via Play Developer API + RTDN. |
| **Credit Wallet, Ledger & Referrals** | **Missing** | No wallet/ledger collections in `firestore.rules`, `AppDatabase.kt`, or backend. | Server-only Firestore `wallets`, `ledger_entries` (purchased vs welcome vs referral separation), `entitlements`, `purchase_records`, `referrals`, Play Install Referrer. |
| **AdMob Advertising** | **Missing (Explicitly Excluded in Privacy Dialog)** | `play-services-ads` absent; `MainTabsViews.kt:891` states *"NexzyMoney does not include third-party advertising SDKs, Firebase Analytics, or Crashlytics tracking."* | Conditional AdMob SDK initialization ONLY for non-ad-free users after consent & Privacy Policy update (`MainTabsViews.kt` + Play Data Safety + `https://nexzy.online/privacy-policy`). |
| **First-Party Sponsorships** | **Partially Implemented (Static UI Placeholder)** | `AffiliateModels.kt` (`5` hardcoded offers, `"NEXZYFREE"` promo), `AffiliateComponents.kt` (rendered in `DashboardPreviewSection`, `CurrencyConverterView`, `SipCalculatorScreen`, `CalculatorDetailSheet`, `FireCalculatorScreen`; CTA only shows a `Toast`). | Backend-driven `sponsorship_campaigns` across 9 financial verticals managed in `admin.nexzy.online`, real browser deep-link + server CPC/CPM/impression logging, `"Sponsored"` badge, zero interference with organic math/rankings. |
| **Backend & Admin Panel** | **Missing** | `firebase.json` configures only Firestore/Storage rules (named DB `ai-studio-android-nexzymon-...`); no Cloud Functions, no `admin.nexzy.online` Hosting, no custom claims, no audit logs. | Cloud Functions v2 (Node/TS), Firestore/Storage strict rules, Identity Platform MFA + `owner`/`developer` custom claims, Web App Check (`reCAPTCHA Enterprise`), `admin.nexzy.online` React/Next SPA. |

---

## 3. Critical Architectural Conflicts & Resolutions

1. **Duplicate Free AI Credits Conflict (`50` Welcome vs `50` AI Trial):**
   - *Conflict:* Prompt 5A/6A left an open "50 AI trial credits" proposal alongside Prompt 6C's new **50 welcome credits**.
   - *Resolution:* **Strictly consolidated.** The single **50 welcome credits** granted once upon verified account registration **IS** the complete free AI trial allowance. Total initial credit grant = `50` credits.
2. **`₹49` Repeat Pack Margin Conflict (`3.8-flash` Jan 2027 2× Price Jump):**
   - *Conflict:* `₹49` gross yields only **`₹35.30` net** (`₹0.0706/credit`) under 18% GST + 15% Play fee (or `₹29.07` under 30% Play fee). Under the prior `5/15/30/50` weights and Jan 2027 `3.8-flash` pricing (`$1.50/$7.50` per 1M tokens), heavy `Chat Pro` (`₹1.734`) drops `₹49` gross margin to **`18.1%`**, and worst-case `DocScan` (`₹3.469`) drops it to **`1.7%`** — violating the `>= 50%` contribution margin target.
   - *Resolution:* Keep `₹49` SKU price fixed as approved; **recommend revised credit weights** (`5` Chat Lite / `10` Inline Lite / `20` Inline Pro / `45` Chat Pro / `75` Doc Scan) paired with `3.5-flash-lite` default chat routing, prompt context trimming (`<1,500` sys chars), `maxOutputTokens` caps, and Doc Scan payload tightening (`<=30,000` chars / `<=8 MB`). Final weights await owner sign-off (`D-03`).
3. **Permanent Ad-Free After Single `₹49` Purchase Risk:**
   - *Conflict:* Granting perpetual AdMob removal after a single `₹49` (`₹35.30` net) repeat pack or `₹79` (`₹56.91` net) first pack eliminates future ad LTV from light users. Conversely, `₹49`/`₹79` users who later buy more packs or engage with partner offers remain high-LTV.
   - *Resolution:* Documented as a **First-Order Commercial Policy Decision (`D-02`)** with Option A (Lifetime Ad-Free after 1st non-refunded pack — strongest conversion & user goodwill, recommended if sponsorship marketplace remains open) vs Option B (Time-boxed 90/180/365-day Ad-Free window per pack or cumulative spend threshold).
4. **Firebase Phone OTP SMS Cost (`~$0.07` / `₹6.48` per SMS in India):**
   - *Conflict:* Google Cloud Identity Platform grants only **10 free SMS/day** per project; every Indian SMS OTP beyond that costs **`$0.07` (~`₹6.48`)** including abandoned attempts. A single OTP login costs **3.7×** more than all `50` welcome credits combined!
   - *Resolution:* Enforce Play Integrity App Check before SMS dispatch, `60s→120s` OTP resend cooldowns, strict device/IP/phone rate caps, long-lived Firebase sessions (no unnecessary re-OTP), and recommend Google Sign-In as the primary frictionless zero-cost login button while fully supporting Phone OTP and Facebook Login.
5. **Privacy Policy & Play Store Compliance Conflict (`MainTabsViews.kt` + Financial Features Declaration):**
   - *Conflict:* `MainTabsViews.kt:891` explicitly states *"NexzyMoney does not include third-party advertising SDKs, Firebase Analytics..."*, and Play Console's **India Financial Features Declaration** imposes strict lender/LSP rules if in-app personal loan facilitation is detected.
   - *Resolution:* Update in-app Privacy Policy, `https://nexzy.online/privacy-policy`, and Play Data Safety before releasing AdMob/Analytics; scope first-party sponsorships strictly as **outbound editorial/sponsored placements** (display + click-out URL to SEBI/RBI/IRDAI-regulated partners, zero in-app loan application capture) and complete legal review (`D-09`, `D-10`).

---

## 4. Document Suite Index (`/docs/`)

| Document | Scope & Purpose |
| :--- | :--- |
| `docs/PROMPT_6C_ARCHITECTURE_AMENDMENT_REPORT.md` | Master architectural amendment report (this document) |
| `docs/NEXZYMONEY_MONETIZATION_SPEC.md` | `₹79`/`₹49` Play Billing SKUs, wallet/ledger rules, credit metering, AdMob & ad-free rules, referrals |
| `docs/NEXZYMONEY_IDENTITY_AND_ENTITLEMENTS_SPEC.md` | Google + Phone OTP + Facebook canonical auth, linking, conflict handling, welcome bonus, lifetime quotas, DPDP deletion |
| `docs/NEXZYMONEY_SPONSORSHIP_PLATFORM_SPEC.md` | First-party contextual sponsorships across 9 categories, billing/invoicing, anti-bias safeguards, legal/Play compliance |
| `docs/ADMIN_PANEL_UPDATED_BLUEPRINT.md` | `admin.nexzy.online` 12 modules, Owner vs Developer RBAC, MFA, Web App Check, WORM audit logs |
| `docs/CREDIT_UNIT_ECONOMICS.md` | Verified `₹79` vs `₹49` financial model (`2026` & `2027` Gemini rates, OTP SMS, welcome/referral COGS, separate Ad/Sponsor model) |
| `docs/DECISION_REGISTER.md` | Complete table of Owner-Approved decisions (`A-01`..`A-14`) vs Pending Decisions (`D-01`..`D-11`) |
| `docs/IMPLEMENTATION_ROADMAP_UPDATED.md` | Dependency-ordered Phases **A through I**, QA gates, staging sign-off, and post-QA Owner/Developer training deliverables |
