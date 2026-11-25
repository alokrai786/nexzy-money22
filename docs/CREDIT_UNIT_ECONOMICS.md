# NexzyMoney — Credit Unit Economics (`₹79` First Pack vs. `₹49` Repeat Pack)
**Date:** November 24, 2026  
**FX Baseline:** `₹92.50 / USD` (Stress scenario: `₹95.00 / USD`)  
**Target Gross Contribution Margin on Paid Packs:** `>= 50%` (after GST, Play fee, AI COGS, and variable backend ops)

---

## 1. Explicit Pricing & Infrastructure Assumptions

1. **Google Play SKUs (`500` Credits Each):**
   - **First Pack (`nexzy_credits_500_intro`):** `₹79` gross INR.
   - **Repeat Pack (`nexzy_credits_500_repeat`):** `₹49` gross INR.
2. **Taxes & Play Fee Assumptions:**
   - **Standard GST-Registered Case (18% GST + 15% Play Store <=$1M Tier):**
     - `₹79` gross → `₹66.95` ex-GST (`₹12.05` GST) → `₹10.04` Play fee → **`₹56.91` net proceeds (`₹0.1138 / credit`)**.
     - `₹49` gross → `₹41.53` ex-GST (`₹7.47` GST) → `₹6.23` Play fee → **`₹35.30` net proceeds (`₹0.0706 / credit`)**.
   - **30% Play Fee Stress Case (`>$1M` revenue or ineligible for 15% tier, with 18% GST):**
     - `₹79` → **`₹46.86` net (`₹0.0937 / credit`)**; `₹49` → **`₹29.07` net (`₹0.0581 / credit`)**.
   - **Pre-GST Threshold Case (`<₹20L` turnover, non-interstate / exempt, 15% Play fee):**
     - `₹79` → **`₹67.15` net (`₹0.1343 / credit`)**; `₹49` → **`₹41.65` net (`₹0.0833 / credit`)**.
3. **Gemini Token Rates (USD per 1M Tokens) — Verified Models in Repo (`GeminiChatService.kt`, `LoanCardTermsAnalyzerService.kt`):**
   - `gemini-3.5-flash-lite`: **`$0.30` input / `$2.50` output**.
   - `gemini-3.8-flash` (Current 2026 preview/launch rate): **`$0.75` input / `$3.75` output**.
   - `gemini-3.8-flash` (**Effective Jan 1, 2027 2× rate** — ~38 days post-Nov 24, 2026): **`$1.50` input / `$7.50` output**.
4. **Google Cloud Identity Platform Phone OTP Rate (India):**
   - Free tier: `10` SMS/project/day.
   - Paid India SMS rate: **`$0.07 USD / SMS` (`₹6.48 / SMS` @ `₹92.50`)**, billed per dispatched SMS including retries/abandonment.
5. **AdMob & First-Party Sponsorship Revenue:** Modeled **strictly separately** below (`Section 6`) so core AI credit pack profitability NEVER relies on ad subsidies.

---

## 2. Verified Per-Operation AI & Backend Variable Costs

Based on directly measured prompt sizes in `GeminiChatService.kt` (`7,894` chars uncached sys+rules ≈ `2,000–2,255` tok), `AskGeminiAnalysisDialog.kt` (`853` chars sys), and `LoanCardTermsAnalyzerService.kt` (`4,431` chars sys + up to `60,000` pasted chars):

| Operation Profile | Model | Typical Tokens (In / Out) | Cost @2026 (`₹92.50`) | Cost @Jan 2027 (`₹92.50`) | Stress @2027 (`₹95.00`) |
| :--- | :--- | :---: | :---: | :---: | :---: |
| **Chat Lite (Current Uncached)** | `3.5-flash-lite` | `3,200 / 450` | `₹0.193` | `₹0.193` | `₹0.198` |
| **Chat Lite (Prompt-Trimmed)** | `3.5-flash-lite` | `1,500 / 450` | **`₹0.146`** | **`₹0.146`** | `₹0.150` |
| **Chat Pro (Uncached)** | `3.8-flash` | `4,500 / 750` | `₹0.572` | **`₹1.145`** | `₹1.176` |
| **Chat Pro (Trimmed Sys/History)** | `3.8-flash` | `2,000 / 650` | `₹0.364` | **`₹0.728`** | `₹0.748` |
| **Chat Pro (Worst Case Uncapped)** | `3.8-flash` | `6,500 / 1,200` | `₹0.867` | **`₹1.734`** | `₹1.781` |
| **Inline "Ask AI" (`Lite`)** | `3.5-flash-lite` | `1,200 / 350` | **`₹0.114`** | **`₹0.114`** | `₹0.117` |
| **Inline "Ask AI" (`3.8-flash`)** | `3.8-flash` | `1,200 / 350` | `₹0.205` | **`₹0.409`** | `₹0.420` |
| **Policy / Loan Doc Scan (Typical)** | `3.8-flash` | `6,500 / 1,200` | `₹0.867` | **`₹1.734`** | `₹1.781` |
| **Policy / Loan Doc Scan (Worst Case)** | `3.8-flash` | `15,000 / 2,000` | `₹1.734` | **`₹3.469`** | `₹3.562` |
| **Local PDF Export / CardMatch Compare / Calc** | Local | `0` | `<₹0.02` Cloud Run/Firestore write | `<₹0.02` | `<₹0.02` |

---

## 3. Credit Weight Conflict Analysis on `₹49` Repeat Pack (Jan 2027 Pricing)

At `₹49` gross (`₹35.30` net under 18% GST + 15% Play fee), **maximum allowable AI COGS to hit `>= 50%` contribution margin is `₹17.65 / pack` (`₹0.0353 / credit`)**.  
Under the old Prompt 5A baseline (`5 / 15 / 30 / 50`), the `₹49` repeat pack **fails** the `>= 50%` margin gate once `3.8-flash` doubles on Jan 1, 2027:

| Scenario (`2027` Gemini Rates, `₹92.50/USD`) | Weight | Uses / 500 Cr | 500 Cr AI COGS | `₹79` Margin (`₹56.91` net) | `₹49` Margin (`₹35.30` net) | Verdict vs `>=50%` Gate |
| :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| **Old 5A: Chat Lite Uncached** | `5` | `100.0` | `₹19.29` | `66.1%` | **`45.4%`** | **FAILS on `₹49`** (needs prompt trim) |
| **Old 5A: Chat Pro Typical** | `30` | `16.7` | `₹19.08` | `66.5%` | **`45.9%`** | **FAILS on `₹49`** |
| **Old 5A: Chat Pro Worst Case** | `30` | `16.7` | `₹28.91` | `49.2%` | **`18.1%`** | **SEVERE MARGIN EROSION** |
| **Old 5A: Doc Scan Typical** | `50` | `10.0` | `₹17.34` | `69.5%` | `50.9%` | Borderline |
| **Old 5A: Doc Scan Worst Case** | `50` | `10.0` | `₹34.69` | `39.0%` | **`1.7%`** | **UNPROFITABLE (`-19.3%` @ 30% Play)** |
| **Recommended v2: Chat Lite Trimmed** | **`5`** | `100.0` | `₹14.57` | **`74.4%`** | **`58.7%`** | **PASSES** |
| **Recommended v2: Inline Lite** | **`10`** | `50.0` | `₹5.71` | **`90.0%`** | **`83.8%`** | **PASSES** |
| **Recommended v2: Inline `3.8-flash`** | **`20`** | `25.0` | `₹10.23` | **`82.0%`** | **`71.0%`** | **PASSES** |
| **Recommended v2: Chat Pro (`3.8-flash`)** | **`45`** | `11.1` | `₹12.72` | **`77.6%`** | **`64.0%`** | **PASSES** (`45.4%` worst uncapped) |
| **Recommended v2: Doc Scan (`3.8-flash`)** | **`75`** | `6.7` | `₹11.56` | **`79.7%`** | **`67.2%`** | **PASSES** (cap payload `<=10k` in tok!) |

**Resolution Summary:** Keep **`₹49` Repeat Pack fixed**, enforce **`3.5-flash-lite` as default Chat/Inline model** + **prompt context trimming** + **Doc Scan `<= 10,000` input token cap** (`<= 30k` chars / `<= 8 MB`), and adopt **Recommended Weight Schedule v2 (`5 / 10-Lite / 20-ProInline / 45-ChatPro / 75-DocScan`)** (`D-03` pending owner confirmation).

---

## 4. Cohort Sensitivity: Welcome Credits, Free Allowances, Refunds & Phone OTP CAC

### 4.1 Per-User Free Acquisition & Trial Cost
| Free / Auth Cost Component | Typical Cost per Registered Free User | Worst-Case Cost | Mitigation |
| :--- | :---: | :---: | :--- |
| **50 Welcome Credits** (consumed ~70% blended: `Chat Lite` + `Inline` or `1` `Chat Pro`) | **`₹1.20`** | `₹1.93` | Server-only `1x` per canonical UID + HMAC tombstone |
| **1 Free Policy Scan** (assuming ~15% of free users actually scan 1 doc) | `₹0.26` avg (`15% × ₹1.73`) | `₹3.47` (`100%` worst) | Cap doc payload `<=10k` in tokens; pre-check file validity |
| **5 Free PDF Exports + 2 Card Comparisons** | **`₹0.05`** (local compute) | `<₹0.15` | Deterministic local PDF/CardMatch; Firestore counter only |
| **Phone OTP SMS Verification** (`$0.07/SMS`, only if Phone OTP selected) | **`₹9.71`** (`1.5` SMS avg) | `₹19.43+` (retries) | **Critical Cost Driver!** Require App Check, `60s→120s` cooldown, 3/24h cap, highlight Google Sign-In (`₹0`) first |

### 4.2 Blended Unit Economics Including Refunds (`2%`–`5%`) & Conversion (`2%`–`5%` Paid)
Assuming **100 registered users** (70% Google/FB `@ ₹0` auth, 30% Phone OTP `@ ₹9.71` avg → blended Phone OTP cost = `₹2.91/user` across cohort), blended free AI/doc COGS = `₹1.50/user`:
- **Total Free User Cohort Variable Cost (100 users):** `₹291` (Phone OTP) + `₹150` (Free AI + Policy Scan) + `~₹30` (Firestore/App Check) = **`₹471` (`₹4.71 / registered user`)**.
- **At `3%` Conversion to Paid (`3` buyers per 100 users, buying avg `1× ₹79` + `1.5× ₹49` over 12 months):**
  - Gross Pack Revenue: `3 × (₹79 + 1.5 × ₹49) = ₹457.50`
  - Less 18% GST & 15% Play fee: **`₹329.55` net pack revenue**.
  - Less `3%` refund allowance (`~₹9.89`) & buyer AI COGS under v2 weights (`~₹90` across `3 × 1,250` credits): **`₹229.66` net pack profit**.
  - **Net Credit-Only Margin Check:** Pure `3%` payer conversion at `₹79/₹49` does **NOT** fully pay for `30%` Phone OTP SMS CAC across the `97%` non-paying cohort (`₹229.66 - ₹471 = -₹241.34`) **UNLESS**:
    1. Phone OTP share stays low (`<=10%` of sign-ups, or `>=5%` payer conversion, or `~2.5+` packs/buyer), **AND/OR**
    2. **AdMob (on free 97%) + First-Party Sponsorships** monetize the non-paying cohort (`Section 6`)!
- **Key Managerial Takeaway:** Every paid pack itself is **highly contribution-positive (`65%–80%` gross margin)** under v2 weights, **and** Phone OTP SMS cost (`₹6.48/SMS`) is the **single largest unmonetized cash leak** in the free tier — far larger than the `50` welcome AI credits (`₹1.46–₹1.93`)!

---

## 5. Referral Programme Liability (`100` Credits, Max `5/Month`)

- **Max Monthly Referral Liability per Referrer:** `500` credits/month (`= 1` full pack!).
- **COGS of 100 Referral Credits (under v2 weights):**
  - If spent on `Chat Lite`: `20 × ₹0.146 = ₹2.92`.
  - If spent on `Chat Pro (2027)`: `2.22 × ₹1.145 = ₹2.54`.
  - If spent on `Doc Scan (2027)`: `1.33 × ₹1.734 = ₹2.31`.
- **Actual Direct AI Cash Cost per `100` Referral Credits = `₹2.31–₹2.92`** (`₹11.55–₹14.60` at full `5/month` cap).
- **Primary Financial Risk (Cannibalization, not AI Cost):** If a high-intent buyer earns `500` referral credits/month easily via low-quality installs, they skip buying `₹49` packs (`₹35.30` opportunity cost) AND potentially avoid Phone OTP friction checks. Therefore `D-05` recommends requiring **verified registration + unique Play Integrity device + `>=2` active app sessions OR `24h` retention** before releasing referral credit.

---

## 6. Separate Advertising & First-Party Sponsorship Revenue Model (Non-Subsidized)

| Revenue Stream | Applies To | Indicative India Benchmark (2026) | Illustrative Monthly Yield per `10,000` MAU |
| :--- | :--- | :--- | :--- |
| **AdMob Minimal Tier** (Safe browse banners/native only; zero interstitials) | Free users (`~95%–97%`) | Blended banner/native eCPM `₹20–₹45` (~`2–3` safe impressions/session × `4` sessions/mo) | `9,600 × 10 imp / 1,000 × ₹30 ≈ ₹2,880 / month` |
| **First-Party Sponsorships** (9 BFSI verticals: Loans, SIP, CardMatch, Tax, GST, Insurance) | Contextual / Opt-in Partner Marketplace | Direct CPC (`₹15–₹60/click`) or Fixed Monthly Slot (`₹15,000–₹75,000/slot` as scale grows) | At `1.5%` CTR on `10,000` MAU (`150` qualified clicks × `₹25` CPC) = **`₹3,750 / month`** (scales nonlinearly with partner retainers!) |

> **Economic Conclusion:** `₹79` First Pack + `₹49` Repeat Pack monetization is **self-sustaining on a per-pack contribution basis (`65%–80%` margin)** under Prompt 6C's `5/10/20/45/75` credit weights and `3.5-flash-lite` default routing, while **First-Party BFSI Sponsorships + disciplined Phone OTP rate-limiting** carry the free-tier acquisition & SMS authentication overhead.
