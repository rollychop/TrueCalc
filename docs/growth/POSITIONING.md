# TrueCalc positioning and growth plan

> Research date: 2026-12-08. Evidence caveat: web search returned mostly store-listing pages and
> third-party trackers. Rating/install numbers below are approximate or missing, and review
> complaint evidence is anecdotal. Verify live Play pages before quoting any number externally.

## One-sentence positioning

TrueCalc is the ad-free, offline, search-first calculator for everyday Indian money maths: type
"emi 25l 9% 20y" or "2500 + 18% gst", get the answer instantly, and share it as a link or image.

## Target users

1. **Salaried urban Indians (25-40)** checking home/car loan EMIs, FD/RD returns and GST on a bill,
   often a few times a month, usually in a hurry.
2. **Small shop owners and freelancers** who add or remove GST, compute discounts and split bills,
   and want it fast with no ad interruptions.
3. **Students and families** using percentage, age, date, unit and BMI tools.

The recurring job: "get a trustworthy number in under 10 seconds, with lakh/crore formatting and
Indian rules, without a login or an ad."

## What exists today (from code and store copy)

16 tools: EMI (processing fee, stamp duty and other charges, amortisation), Compound Interest, Simple Interest, FD,
RD, GST (GST 2.0 slabs), Percentage, Discount, Split Bill/Tip, Age, Date, Unit Converter, Basic
Calculator, BMI, Calorie, Ideal Weight. Plus search that calculates, favourites, history, shortcuts,
share as link/image, light/dark, offline, no ads. Not built yet: SIP/lumpsum/step-up, loan
prepayment, PPF, income tax, widgets, Hindi, smart assistant (planned, `docs/smart-assistant/`).
(`ui/screens/mutual_fund/` is an empty folder.)

## Differentiators (honest assessment)

| Claim | Real? | Strength |
|---|---|---|
| No ads, no sign-up | Yes | Strong, but easy for others to copy. Competitors monetise with ads or paid ad removal, and one RK Apps review complains ads persist after paying |
| Offline | Yes | Weak as a headline: many small calculators are offline (e.g. Finn360 claims it). Table stakes, not a moat |
| Search that calculates ("18% of 2500") | Yes, shipped | Strongest unique UX: no competitor found does natural-ish queries on the home screen |
| Shareable link that reopens with the same numbers | Yes | Distinctive, and it is a built-in acquisition loop |
| Indian specifics (lakh/crore, GST 2.0) | Partly | Good, but slab accuracy must be kept current |
| Offline natural-language assistant | Planned | Potentially a real moat, but it is a large effort; ship the cheap search wins first |
| Accuracy | Unproven | 138 unit tests and BigDecimal help, but the "How it's calculated" panel is where trust is shown to users |

**Weakness to be honest about:** TrueCalc has fewer finance tools than the leading
"all financial calculators" apps (no SIP, prepayment, PPF, tax). Today it wins on feel and speed,
not breadth. Breadth in India finance is what most competing listings sell on.

## Competitor snapshot

| App | Store data found | Positioning / features | Gaps or complaints seen | Source |
|---|---|---|---|---|
| EMI Calculator (Continuum) | ~4.3 stars, ~19k ratings, 5M+ downloads, ~#52 India Finance (AppBrain) | Single-purpose EMI, high volume | Not documented in what I could read; ads typical for category | [AppBrain](https://www.appbrain.com/app/emi-calculator/com.continuum.emi.calculator) |
| Financial Calculator India (RK Apps) | ~4.8 on Play, few new ratings | Broad India finance set, paid ad-free tier | Review: ads still shown after paying | [chrome-stats](https://chrome-stats.com/d/com.rkayapps.financeindia), [RK Apps](https://play.google.com/store/apps/developer?id=RK+Apps) |
| FinSmart: EMI, GST Calculator | 100+ installs, no rating | EMI/GST/SIP/FD bundle; near-identical title to ours | New and tiny | [Play](https://play.google.com/store/apps/details?id=fin.app) |
| Banker's Calculator (Finn360) | 50+ installs | EMI, SIP, FD, income tax, offline | New and tiny | [Play](https://play.google.com/store/apps/details?id=com.finn360) |
| BYAZ: Save Loan Interest | not retrieved | Loan interest-saving / prepayment angle | n/a | [Play](https://play.google.com/store/apps/details?id=in.byaz) |
| Loan Planner / EMI Calculator & Loan Planner | not retrieved | Prepayment, reduce-EMI vs reduce-tenure modes | One reviewer asked for prepayment; "constantly showing ads" in aggregator reviews | [justuseapp reviews](https://justuseapp.com/en/app/1491902865/emi-calculator-loan-manager/reviews) |
| Category-wide | SIP-keyword apps: median ~29k installs, avg rating ~2.4 (AppGoblin, competitor-set, not one app) | Many clones | Low average rating implies quality headroom | [AppGoblin](https://appgoblin.info/apps/net.smartlogic.indgstcalc/keywords) |

Not researched (no data retrieved): Groww/ET Money/ClearTax in-app calculators, Google's built-in
calculator, Hindi-first calculator apps. These are the real incumbents for SIP and tax intent and
should be checked manually.

**Recurring themes** (anecdotal): ads, clutter and paywalled ad removal; missing prepayment in
simpler EMI apps; thousands of near-identical clones with no differentiation; thin trust signals
(no formula shown).

## Why install and why keep it

- **Install:** the Play title matches the two highest-intent queries (EMI, GST), and the listing
  promises "ad-free, offline, answers in search." Screenshots must show the search answering a query.
- **Keep:** it is the fastest path from a thought to a number (pinned tools, shortcuts, recents), and
  results are shareable. Retention depends on repeat use cases (loan check-ins, bills, tax season),
  so the missing finance tools below matter more than polish.

## Ranked improvements (user value x effort; retention and ratings focus)

Score = value (1-5) / effort (1-5, higher = more work). Ordered by that ratio, ties by retention.

| # | Improvement | Value | Effort | Why |
|---|---|---|---|---|
| 1 | **Loan prepayment in EMI** (extra monthly/lump sum; reduce tenure vs reduce EMI; interest saved) | 5 | 2 | The most common repeat-use finance question in India; reuses EMI maths; differentiates from basic clones |
| 2 | **SIP / lumpsum / step-up SIP** (Phase 4 already specced) | 5 | 2 | Highest search volume finance tool we lack; `mutual_fund/` folder is empty; also fills the Play description gap |
| 3 | **In-app review prompt at a success moment** (Play In-App Review API after the 3rd saved/shared result on separate days; never on first launch or after an error; once per version) | 4 | 1 | Cheapest lever on rating and ranking; a low-star funnel via a quiet "Send feedback" in Settings protects the score |
| 4 | **Share result as a clean image card** with app name (link sharing already exists) | 4 | 1 | Acquisition loop for every share; verify it is polished and branded |
| 5 | **"How it's calculated" formula panel + rounding notes** on every tool | 4 | 1 | Delivers on the "True" in TrueCalc; builds trust where competitors are opaque |
| 6 | **Hindi localisation** (strings, then Hinglish search keywords: "byaj", "kist", "karj") | 4 | 3 | Large untapped audience; competitor coverage unverified; search keywords for Hindi are cheap first |
| 7 | **Home-screen widgets (Glance)**: basic calculator and one pinned tool | 4 | 3 | Daily visibility; strong retention for utilities (already Phase 5) |
| 8 | **PPF / FD-RD-NSC family + CAGR + inflation** (stable formulas) | 3 | 2 | Cheap breadth, and each is an SEO/search intent entry |
| 9 | **Income tax: old vs new regime** per FY with versioned slabs | 5 | 5 | Highest value around Jan-Mar and Jul; seasonal retention spike; high ongoing maintenance, so ship a single FY, salaried only, with a visible "FY 2026-27" label |
| 10 | **Search upgrades**: more natural queries ("emi for 25 lakh 9% 20 years"), recents of answers, then the offline assistant | 4 | 4 | The differentiator; QueryNormalizer groundwork exists in `docs/smart-assistant/`; build on shipped search before native models |

Honourable mentions: Number-to-words in lakh/crore (cheques, invoices; small), GST invoice
helper with reverse GST, currency tool with cached rate, a "save to history with a label" action.

## Suggested sequence

1. **Weeks 1-2:** #3, #4, #5 (low effort, immediate rating and trust effect).
2. **Weeks 2-5:** #1, #2, then #8.
3. **Weeks 5-8:** #6 Hindi, #7 widgets.
4. **Before Jan:** #9 tax, if there is capacity. **Then** #10 assistant.

## Metrics to watch (Play Console and Firebase, already integrated)

Day-1/Day-7 retention, search-to-result rate (do queries return an answer), share count per user,
rating after review-prompt rollout, uninstall rate by version, and which tools get opened most
(to decide where depth beats breadth).

## Open questions

- Pull live Play numbers for the top 10 EMI/GST/SIP apps and read 1-star reviews directly; I could
  not confirm complaint frequency from this research.
- Confirm Hindi competitor coverage before sizing #6.
- Decide whether no-ads is a permanent promise; it limits monetisation to donations or a
  one-time pro tier.
