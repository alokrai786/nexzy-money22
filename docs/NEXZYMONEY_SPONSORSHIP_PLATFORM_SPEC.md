# NexzyMoney — First-Party Contextual Sponsorship & Partnership Platform Specification
**Status:** Architecture Specification (Implementation Deferred to Phase E & Phase G)  
**Admin Control Plane:** `admin.nexzy.online`  
**Existing UI Foundation Found in Repo:** `AffiliateModels.kt`, `AffiliateComponents.kt` (currently static hardcoded placeholder with Toast-only CTA)

---

## 1. Strategic Distinction: Third-Party AdMob vs. First-Party Sponsorships

NexzyMoney maintains two **strictly separated** commercial ad systems:

| Dimension | Third-Party AdMob Network | First-Party Sponsorship & Partnership Platform |
| :--- | :--- | :--- |
| **Control & Inventory** | Google AdMob automated auction | Direct partner campaigns managed by Owner in `admin.nexzy.online` |
| **Verticals** | Generic programmatic ads | Targeted across **9 NexzyMoney financial verticals** (Section 2) |
| **Pricing Models** | Programmatic eCPM | **Fixed monthly/weekly slot fee, CPC (Cost Per Click), CPM, or CPA/affiliate** (managed & invoiced directly) |
| **Paid User Behavior** | **100% Removed** once `adFree == true` | Paid users keep voluntary access to Partner Offers tab/sheet; contextual card visibility for paid users controlled by Owner flag (`D-02`) |
| **Disclosure** | AdMob standard `"Ad"` badge | Mandatory high-contrast **`"Sponsored"`** or **`"Sponsored Partner"`** badge + regulatory disclaimer |

---

## 2. Supported Sponsorship Categories & Placement Mapping

Upgrade `AffiliateCategory` (`AffiliateModels.kt`) into a remote-configured `SponsorshipCategory` taxonomy covering all 9 required verticals:

1. **`GST`** — GST filing software, invoicing platforms, CA-assisted GST compliance (`GST Calculator`, `Invoice / Margin tools`).
2. **`INCOME_TAX`** — ITR e-filing portals, CA tax review services, ELSS / NPS Section 80C/80CCD partners (`Income Tax FY 2026-27`, `HRA`, `Gratuity`, `NPS`). *(Strict math separation in Section 4!)*
3. **`CARD_MATCH`** — Issuer credit card partner cards (`CardMatch` results/detail screen — *strictly separate `"Sponsored"` card slot above/below organic match list, NEVER altering organic match rank!*).
4. **`HOME_LOAN`** — Scheduled banks, HFCs, balance transfer partners (`Home Loan EMI`, `Loan Prepayment`, `Rent vs Buy`, `Loan Switch`).
5. **`PERSONAL_LOAN`** — RBI-regulated banks/NBFCs (`Personal Loan`, `Car Loan`, `Debt Payoff`). *(Must pass Google Play India Financial Features check — Section 5!)*
6. **`SIP`** — Direct mutual fund platforms, SEBI-registered RIA/distributors (`SIP`, `Step-Up SIP`, `Crorepati SIP`, `SWP`, `Lumpsum`, `CAGR`, `1 Crore Goal`).
7. **`INSURANCE`** — IRDAI-licensed term life & health aggregators/insurers (`Emergency Fund`, `Life/FIRE planners`).
8. **`RETIREMENT`** — NPS Tier-1/II POPs, annuity/FD platforms (`Retirement`, `FIRE Engine`, `PPF`, `EPF`, `SSY`, `FD`).
9. **`BUSINESS_LOAN`** — MSME working capital / Udyam lenders (`Break-Even`, `Profit Margin`, `Business ROI`, `GST` tools).

### Existing Repo Integration Path
- Replace static `AffiliateRepository.featuredOffers` (`AffiliateModels.kt`) with `SponsorshipRepository` backed by Firestore `sponsorship_campaigns` (cached locally in Room / memory with TTL, filtered client-side by `category` and `isActive`).
- Upgrade `AffiliateOfferDetailSheet` (`AffiliateComponents.kt:464-472`, which currently only shows a `Toast`) to:
  1. Call Cloud Function / HTTPS endpoint `trackSponsoredClick(campaignId, placementId, appCheckToken)` (or signed redirect URL `https://go.nexzy.online/c/{campaignId}?p={placement}`) returning verified partner destination URL.
  2. Open destination via `CustomTabsIntent` / external browser (`ACTION_VIEW`) with UTM + partner ref tag.
  3. Preserve offline fallback cleanly (hide sponsorship slot or display neutral placeholder without fake clicks when offline).

---

## 3. Campaign Management, Billing, Invoicing & Analytics (`admin.nexzy.online`)

### 3.1 Firestore Data Model (Owner-Write Only; Read-Only Public Active Campaigns)
- **`partners/{partnerId}`:** Legal entity name, brand name, category licenses (SEBI/RBI/IRDAI/CIN/GSTIN), contact email, billing address, verification status (`PENDING_DOCS | VERIFIED | SUSPENDED`), verified regulatory registration ID shown in disclaimer.
- **`sponsorship_campaigns/{campaignId}`:**
  - `partnerId`, `category`, `targetCalculatorIds[]`, `placementSlot` (`HOME_PARTNER_CARD | CALC_RESULT_CONTEXT | CARDMATCH_SPONSOR_SLOT | PARTNER_DIRECTORY`)
  - `title`, `headlineBenefit`, `description`, `keyPerks[]`, `ctaText`, `promoCode`, `destinationUrl`, `regulatoryDisclaimer` (e.g., `"SEBI Reg: INZ... | Sponsored Partner"`)
  - `pricingModel` (`FIXED_FEE | CPC | CPM`), `rateInr` (paise/INR), `monthlyBudgetCapInr`, `dailyClickCap`, `priorityWeight`
  - `startDate`, `endDate`, `status` (`DRAFT | SCHEDULED | ACTIVE | PAUSED | BUDGET_EXHAUSTED | ENDED | COMPLIANCE_HOLD`)
- **`sponsorship_events/{yyyy-mm-dd}/campaigns/{campaignId}`** (aggregated counters + sampled fraud-filtered event log):
  - `rawImpressions`, `billableImpressions` (1 per user/session per 30-min window), `rawClicks`, `billableClicks` (deduplicated per UID/device per 24h + velocity bot filter).
- **`sponsorship_invoices/{invoiceId}`:**
  - Auto-generated monthly billing summary (`partnerId`, GSTIN, billing period, `billableClicks/Impressions` or `fixedFee`, taxable value, 18% GST CGST+SGST or IGST, total INR, PDF export via admin panel, payment status `DRAFT | ISSUED | PAID | OVERDUE`, UTR/bank reference).

### 3.2 Partner Onboarding & Verification Workflow
1. Owner registers partner in `admin.nexzy.online` → collects corporate PAN, GSTIN, entity registration, and **category-specific regulatory license** (RBI CoR / LSP authorization for Loans, SEBI registration for Mutual Funds/Advisory, IRDAI license for Insurance).
2. Written Partner IO / Insertion Order specifies exact creative copy, risk disclaimers, pricing model, cap, and zero-PII-transfer terms.
3. Campaign cannot transition to `ACTIVE` unless `partner.verificationStatus == "VERIFIED"` and `regulatoryDisclaimer` is non-empty.

---

## 4. Neutrality, Anti-Bias & Privacy Guardrails (Non-Negotiable)

1. **Zero Calculation Interference:** Sponsored campaigns MUST NEVER alter calculator formulas, tax slabs, GST rates, EMI figures, SIP corpus projections, or AI system prompts/analysis conclusions.
2. **Zero CardMatch Organic Ranking Bias:** In `CardMatch`, all 20 (or future expanded) cards are scored strictly by deterministic user-spend fit (`IndianCreditCardRepository`). A sponsored card/offer may appear ONLY in a dedicated slot explicitly badged **`"Sponsored"`** — never boosted artificially into `#1 Organic Best Match`.
3. **Mandatory Clear Labeling:** Every sponsored placement must display `"Sponsored"` / `"Sponsored Partner"` in legible `>= 11sp` muted-contrast text and a clear tap-through regulatory disclaimer.
4. **Zero Silent PII Sharing (DPDP Act 2023):**
   - NexzyMoney **NEVER** transmits user income, loan amount, tax figures, uploaded PDFs, phone numbers, or emails to sponsors upon ad view or outbound click.
   - Outbound URL carries **only** `campaignId`, `placementId`, and `nexzy` UTM source.
   - If future optional lead-gen forms are ever introduced, they require explicit, unbundled, opt-in consent per DPDP Rules 2025 (off by default; not part of v1.0 sponsorship MVP).

---

## 5. Indian Legal & Google Play Store Policy Checkpoints

| Regulation / Policy | Risk to NexzyMoney Sponsorships | Required Control / Owner Action (`D-09`, `D-10`) |
| :--- | :--- | :--- |
| **Google Play Personal Loans & Financial Features Policy (India)** | Featuring `HOME_LOAN` / `PERSONAL_LOAN` partner CTAs may trigger Play Console's **Financial Features Declaration**. Acting as a digital lending facilitator without RBI RE/LSP documentation risks Play Store rejection/removal! | Keep NexzyMoney strictly an **educational calculator + third-party display/click-out publisher** (zero in-app loan applications, zero user credit/KYC collection, zero restricted permissions like `READ_CONTACTS`/`READ_PHONE_NUMBERS`/`ACCESS_FINE_LOCATION`). Have legal counsel verify whether loan partner disclosures (partner bank/NBFC names + representative APR/tenor disclaimer in Play listing) are needed when loan sponsors go live (`D-10`). |
| **ASCI Guidelines for BFSI & Finfluencers** | Promoting investments, insurance, or loans without required disclosures violates ASCI norms. | Enforce mandatory `"Sponsored"` label + partner's SEBI/IRDAI/RBI registration ID & standard market-risk / policy disclaimers in `sponsorship_campaigns.regulatoryDisclaimer`; never frame sponsored offers as personal financial advice from NexzyMoney. |
| **SEBI Finfluencer Circulars** | SEBI-regulated entities are restricted from commercial ties with unregistered investment advisers. | Restrict investment/SIP sponsors to **pure display/affiliate advertisement** of SEBI-registered platforms with explicit disclaimer (`"Not investment advice"` — never personalized stock/fund buy recommendations). |
| **IRDAI Insurance Marketing Rules** | Unlicensed solicitation or commission-sharing for insurance policies is prohibited unless registered (Web Aggregator / Corporate Agent). | Structure `INSURANCE` slots strictly as **fixed-fee / CPM / non-contingent brand advertising** (never per-policy-sold commission or comparison-advice solicitation) unless entity holds IRDAI registration (`D-09`). |
| **DPDP Act 2023 & Rules 2025** | Purpose limitation, explicit consent, notice, erasure by May 2027 enforcement deadline. | Zero financial calculation PII passed to sponsors; update Privacy Policy & consent notices before launch. |
