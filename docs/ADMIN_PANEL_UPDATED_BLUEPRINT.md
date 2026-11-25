# NexzyMoney — Owner & Developer Admin Panel Updated Blueprint (`admin.nexzy.online`)
**Status:** Architecture Blueprint (Implementation Deferred to Phase E)  
**Hosting:** Firebase Hosting (`admin.nexzy.online`) + Cloud Functions v2 (Node.js/TypeScript)  
**Target Roles:** **`owner`** (Full Business, Financial & Governance Control) + **`developer`** (Strictly Scoped Technical & Ops Role)

---

## 1. Security Architecture & Browser vs. Android Controls

| Security Layer | Web Admin Panel (`admin.nexzy.online` — Browser) | NexzyMoney Android App |
| :--- | :--- | :--- |
| **Authentication** | Firebase Auth + **Identity Platform TOTP/SMS MFA mandatory** for all admin accounts (`owner` & `developer`). Email/password or Google Workspace SSO. | Google Sign-In (Credential Manager), Mobile OTP, Facebook Login (no admin access). |
| **Authorization (RBAC)** | Custom claims `{ adminRole: "owner" }` or `{ adminRole: "developer" }` verified server-side on **every** HTTPS Callable / Cloud Function AND Firestore/Storage rule. | Standard user claims (`adminRole` absent). |
| **App Check Provider** | **reCAPTCHA Enterprise** (`ReCaptchaEnterpriseProvider`) enforced on admin Cloud Functions & Firestore. *(Do NOT use Play Integrity on web!)* | **Play Integrity** (`PlayIntegrityAppCheckProviderFactory`) in release (`FirebaseAppCheckManager.kt`). |
| **Recent Login (`auth_time`)** | Sensitive owner mutations (credit grant/clawback, pricing/weight changes, partner approval, campaign publish, role grant, billing settings) require **`auth_time` within `<= 5 minutes`**. | Account deletion requires fresh login (`<= 4–5 minutes`). |
| **CORS vs. Auth** | Strict CORS origin allowlist (`https://admin.nexzy.online`) is **only browser hygiene**, NEVER relied on for security — every endpoint independently verifies Firebase ID token, `MFA` `amr` claim, `adminRole`, `auth_time`, and App Check token. | N/A (native HTTP/Callable SDK). |
| **Audit Logging** | **Append-only WORM `admin_audit_logs`** written exclusively by Cloud Functions (`allow update, delete: if false` in Firestore rules; immutable retention export to Cloud Storage bucket with Object Lock). | User credit ledger `ledger_entries` also append-only (`allow update, delete: if false`). |
| **Data Separation** | Admin panel **NEVER** reads raw user calculation inputs, personal savings goals, EMI reminders, or uploaded loan/card PDF files — even for the Owner! Only aggregated counts, masked UID/hash metadata, purchase/ledger audit records, and error codes are exposed. | User financial data strictly isolated under `users/{uid}` (`isOwner(userId)`). |

---

## 2. Role-Based Access Control (RBAC): Owner vs. Developer

### 2.1 Permission Matrix

| Capability / Module | `owner` | `developer` | Rationale |
| :--- | :---: | :---: | :--- |
| **1. Executive Overview & Revenue Dashboard** (Pack sales, INR net, AI COGS, Sponsorship rev) | **Read** | **Denied** | Commercial revenue & partner payouts are owner-confidential. |
| **2. Pricing, Credit Weights & Pack Config** (`₹79`/`₹49` SKUs, credit cost weights, free allowance counts) | **Read + Write** (MFA + fresh auth) | **Read-Only** (or Denied on pricing) | Prevents unauthorized pricing changes or zero-cost credit bypass. |
| **3. User Wallet Support & Credit Adjustments** (Refund/goodwill grant with mandatory ticket ID) | **Read + Write** (MFA + fresh auth + monthly cap) | **Denied** | Zero developer ability to mint/adjust user credits (`Prompt 6A` rule). |
| **4. Identity, Fraud & Abuse Center** (Phone OTP spikes, tombstone hits, device blocks, referral freezes) | **Read + Write** | **Read (Anonymized Metrics Only)** | Developers can inspect abuse rates; only Owner freezes accounts/campaigns. |
| **5. AI Gateway & Token Cost Telemetry** (Model routing, latency, 4xx/5xx, aggregate token cost) | **Read + Write** | **Read + Ops Controls** (Circuit-breaker fallback, prompt template config with Owner approval or staging) | Allows developer on-call reliability tuning without touching user prompts/docs. |
| **6. Tax & Statutory Remote Config (`FY 2026-27`)** (Tax slabs, GST, PF/PPF/SSY rates, app feature flags) | **Read + Approve Publish** | **Propose Draft / Diff + Rollback Check** | Two-person safety recommended: developer prepares diff, owner approves production publish (`auth_time <= 5m`). |
| **7. First-Party Sponsorships & Partners** (Partner KYC/SEBI/RBI docs, campaigns, CPC/CPM rates, invoices) | **Read + Write** | **Denied** (sees only slot rendering health / schema schema test flag) | Protects partner contracts, tax IDs, rates, and invoicing. |
| **8. AdMob & Ad-Free Policy Controls** (Global AdMob kill switch, placement flags, ad-free rules) | **Read + Write** | **Read + Kill-Switch Safe Mode** | Both can trigger emergency AdMob off switch if SDK crash occurs; Owner owns policy. |
| **9. Referral Programme Controls** (Pause referrals, inspect anomaly clusters, approve payout rules) | **Read + Write** | **Read (Aggregated Funnel Only)** | Prevents referral rule tampering. |
| **10. Technical Telemetry, Build Health & Diagnostics** (App Check pass/fail rates, Cloud Function logs, non-PII crash/error rates, min supported app version) | **Read** | **Read + Write** (Ops alerts, `min_supported_version` emergency banner, debug log levels) | Core developer operational scope. |
| **11. Role & Admin User Management** (Assign/revoke `developer`, rotate keys) | **Owner Only** | **Denied** | Strict least privilege. |
| **12. Immutable Audit Log Viewer** | **Read** (Cannot edit/delete) | **Read (Technical Actions Only)** | Full accountability across both roles. |

### 2.2 Explicit Developer Restrictions (Hard-Blocked in Cloud Functions & Rules)
A `developer` account **CANNOT**:
1. View user financial calculations, tax inputs, goals, EMI reminders, or uploaded Loan/Card documents.
2. View or download Google Play service account keys, Facebook App Secret, Firebase server peppers, or sponsor legal/bank records.
3. Grant, deduct, or refund credits, alter `₹79`/`₹49` pack rules, waive ad-free status, or modify referral reward amounts.
4. Create/approve sponsorship campaigns, view partner GST invoices, or export user email/phone lists.
5. Delete or alter `admin_audit_logs`.

---

## 3. Admin Panel Modules & Daily Operational Workflows (`admin.nexzy.online`)

1. **Executive Overview:** Daily/Monthly Active Users (by Google / Phone OTP / Facebook), first-pack (`₹79`) vs repeat-pack (`₹49`) conversion, AI spend vs budget alert, Phone OTP SMS burn monitor, Sponsorship & AdMob separate revenue KPIs.
2. **Wallet & Purchase Ledger Explorer:** Search by `uid` (masked email/phone display) or Google Play `orderId`; view `purchase_records`, `entitlements`, `ledger_entries`; issue capped owner goodwill credits with mandatory `reasonCode` & audit trail.
3. **AI Cost & Model Governance:** Real-time spend tracker against Gemini `3.5-flash-lite` vs `3.8-flash` (with automatic alert prior to Jan 1, 2027 2× price shift); model routing overrides (`lite` vs `pro`); prompt/maxOutputTokens limits.
4. **Remote Config & Tax Rules Studio:** Versioned JSON editor + automated diff + schema validator for `tax_config_2026_27`, statutory interest rates, feature flags (`enable_income_tax`, `enable_admob`, `enable_sponsorships`, `enable_phone_otp`, `enable_facebook_auth`, `maintenance_mode`).
5. **Sponsorship & Invoice Manager:** Partner verification registry (SEBI/RBI/IRDAI license fields + doc link), campaign scheduler across the 9 verticals, billable CPC/CPM/fixed-fee calculator, monthly GST invoice PDF generator, compliance hold toggle.
6. **Referral & Anti-Abuse Console:** Monthly referral leaderboard, capped `5/month` enforcement log, Play Integrity failure spike graph, Phone OTP SMS velocity alert & per-prefix blocklist.
7. **System Health & Release Gate Console (`Developer` Primary Workspace):** Cloud Function P95 latency, Gemini 429/5xx rate, Billing verification failure rate, App Check attestation ratio, `min_version_code` soft/force update prompt controls.
8. **Security & Audit Trail:** Every state-changing admin action logs `{ actorUid, actorRole, actionType, targetId, beforeDiff, afterDiff, ipHash, authTime, timestamp }` into WORM storage.

---

## 4. Infrastructure & Deployment Prerequisites
- Enable **Google Cloud Identity Platform** (upgraded Firebase Auth tier) to unlock MFA enforcement, blocking functions (`beforeUserSignedIn`), and audit telemetry.
- Deploy `admin.nexzy.online` on **Firebase Hosting** with strict CSP headers (`script-src 'self'`, `frame-ancestors 'none'`).
- Enforce Cloud Functions IAM invoker restrictions + in-function `verifyAdminClaim(context, requiredRole, requireFreshAuthMs = 300_000)`.
- Configure GCP Billing Budgets (`₹1,000 / ₹5,000 / ₹15,000` thresholds) specifically monitoring Gemini API & Identity Platform Phone SMS SKU (`$0.07/SMS`) to auto-alert Owner & Developer on anomalies.
