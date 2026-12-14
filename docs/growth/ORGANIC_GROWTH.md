# TrueCalc organic growth plan (India, en-IN)

Status: research and drafts only. Nothing here has been posted, published or changed in Play Console.
Date: 2026-12-08. Developer account: Klabsin. Current state: almost no installs.

## 0. Research digest and what it means

- Google publishes no ranking weights. Vendor blogs (AppTweak, AppRadar, AppFollow; not official) agree on this order: title keywords > short/long description keywords (Play indexes all) > behavioural signals (install velocity vs category baseline, conversion rate, Day-7/Day-30 retention) > ratings (recency and review velocity matter more than the average) > Android Vitals (crash and ANR rate).
  Sources: apptweak.com/en/aso-blog/google-play-ranking-factors, appradar.com/academy/app-store-ranking-factors
- Limits: title 30, short description 80, full description 4,000 characters. Play policy bans keyword stuffing, emoji or "#1/best/free" claims in the title, and incentivised ratings.
- Implication for a near-zero app: keywords alone will not rank "emi calculator" (tens of thousands of competing apps, per AppGoblin keyword pages). The realistic path is: (a) rank for long-tail and niche phrases the app genuinely does (type-a-question calculator, offline, ad-free, lakh/crore), (b) drive external traffic (website, communities) so install velocity and conversion rise, (c) keep retention and Vitals clean.
- Not verified (no free data found): exact India search volumes for the keywords below. Validate in Play Console > Statistics > Acquisition > Search terms (after ~30 days) and Google Keyword Planner / Search Console for the website.
- Subreddit rules (from search, mirrors dated 2025-26; re-read the live sidebar before every post):
  - r/personalfinanceindia: promotion prohibited in general; mods have announced a weekly promotion window for genuine BFSI tools with its own flair. Verify it still exists.
  - r/IndiaInvestments: strict no self-promotion, with a recurring "Promotional Content" thread where top-level comments about your own product are allowed and you must answer questions. Last example found was March 2025, so confirm it is still run.

## 1. Improved store listing

### 1.1 Title (<=30)
Current: `TrueCalc: EMI & GST Calculator` (30). Fine, but the brand takes the first slot of the most heavily weighted field.
Proposed: `EMI & GST Calculator: TrueCalc` (30, verified). Keywords lead, brand stays. Do not add SIP/Tax until those tools ship (misleading-metadata policy). The repo has a `mutual_fund/` package but no SIP tool id in the tool list; check before claiming.

### 1.2 Short description (<=80)
Proposed: `Home loan EMI, GST, FD, RD & interest calculator. Ad-free, offline, for India` (77 chars, verified; Hindi title 30 and Hindi short 72, verified)
Alternative that leads with the differentiator: `Type "emi 25l 9% 20y" or "18% of 2500" and get answers. EMI, GST, FD, RD.`

### 1.3 Full description draft (about 3,000 chars of 4,000)
```
TrueCalc is a fast, ad-free finance and everyday calculator for India. Calculate your home loan EMI, add or remove GST, work out FD and RD maturity, and more, all offline with no sign-up.

TYPE A QUESTION, GET THE ANSWER
Search "emi 25l 9% 20y", "2500 + 18% gst", "what is 5% of 100" or "5 km to mi". TrueCalc answers instantly and opens the full tool with your numbers filled in. Typos are fine: "intrest" still finds Compound Interest.

LOAN AND EMI CALCULATOR
• Monthly EMI for home loan, car loan and personal loan
• Processing fee, stamp duty and other charges
• Total interest, total payment and a full amortisation schedule
• Understands lakh and crore: 25l, 1.2cr

GST CALCULATOR (NEW SLABS)
• Add GST or remove GST (reverse GST) from a price
• 5%, 18% and 40% slabs or any custom rate
• CGST/SGST split for bills and invoices

SAVINGS AND INTEREST
• Fixed Deposit (FD) calculator: maturity amount and interest earned
• Recurring Deposit (RD) calculator: monthly deposit to maturity value
• Compound interest: daily, monthly, quarterly, half-yearly or yearly
• Simple interest

EVERYDAY TOOLS
Percentage, discount, split bill and tip, age, date difference, unit converter and a clean basic calculator.

HEALTH
BMI, calorie (BMR) and ideal weight calculators.

WHY TRUECALC
• No ads, no account, works fully offline
• Pin favourite tools to the home screen; long-press the icon for search and recent tools
• Share any result as a link or image; the link reopens TrueCalc with the same numbers
• History of past calculations, light and dark themes
• Open source: the code is on GitHub

Made in India, for lakhs, crores, GST and EMIs. Feedback and requests: use the Contact link on our website, truecalc.klabs.in.
```
Note: confirm CGST/SGST split exists in the GST tool before keeping that bullet. Remove any claim not in the build.

### 1.4 Localised listing
Add Hindi (hi-IN) and, once validated, Tamil/Telugu/Marathi/Bengali. Localised listings are indexed per language and Indian users search in Hinglish; add a Hindi listing at minimum.
- Hindi title: `EMI और GST कैलकुलेटर: TrueCalc`
- Hindi short: `होम लोन EMI, GST, FD, RD कैलकुलेटर। बिना विज्ञापन, ऑफ़लाइन, भारत में बना`
- Hindi description: translate section 1.3 and use terms people type: "ईएमआई कैलकुलेटर", "जीएसटी कैलकुलेटर", "लोन कैलकुलेटर", "ब्याज कैलकुलेटर". Have a native speaker review.

### 1.5 Keyword list and rationale
Density target in the full description: each primary phrase 3-5 times, naturally.

| Priority | Keyword | Rationale | Where |
|---|---|---|---|
| Primary | emi calculator | Head term, tough; title match is mandatory | title, short, desc |
| Primary | gst calculator | Head term; new 5/18/40 slabs give freshness | title, short, desc |
| Primary | home loan emi calculator | High intent, lower competition than "emi" | short, desc |
| Primary | loan calculator | Broad, used by casual users | desc |
| Secondary | fd calculator, fixed deposit calculator | Bank FD searches spike on rate changes | short, desc |
| Secondary | rd calculator, recurring deposit | Same | desc |
| Secondary | reverse gst calculator, gst inclusive exclusive | Long tail, genuinely supported | desc |
| Secondary | compound interest calculator | Global term | desc |
| Secondary | percentage calculator, discount calculator | High volume utility | desc |
| Long tail | offline calculator, ad free calculator | Real differentiators, low competition | short, desc |
| Long tail | lakh crore calculator | India-specific, almost no competitors | desc |
| Long tail | car loan emi, personal loan emi, bmi calculator | Per-tool intent | desc |
| Later (needs tool) | sip calculator, mutual fund calculator, income tax calculator new regime FY 2026-27, gratuity, HRA, PPF | Highest search volume in Indian finance; build the tool first, then add the keyword | web first, then listing |

Competitor pattern (AppGoblin/AppBrain listings): titles like "EMI Calculator: Finance App", "Loan EMI Calculator", "Personal Loan EMI Calculator"; they stuff only 1-2 terms and rely on installs built over years. Differentiate on the query-typing feature, not on matching them term for term.

## 2. Website SEO plan (truecalc.klabs.in)

Why: calculator queries are served mostly by web pages, and an app with no installs cannot win Play search on head terms. Web pages can rank, then send users to Play. App Links already claim `https://truecalc.klabs.in/t/...` (manifest pathPrefix `/t/`), so the same paths open the app when installed.

### 2.1 Build order (one static page per tool, fast, mobile-first)
1. `/emi-calculator` (home loan variant: `/home-loan-emi-calculator`)
2. `/gst-calculator` (plus `/reverse-gst-calculator`)
3. `/fd-calculator`
4. `/rd-calculator`
5. `/compound-interest-calculator`, `/simple-interest-calculator`
6. `/percentage-calculator`, `/discount-calculator`
7. `/bmi-calculator`, `/age-calculator`
8. Once built in app: `/sip-calculator`, `/income-tax-calculator-new-regime`, `/gratuity-calculator`
Then variants that match real queries: `/car-loan-emi-calculator`, `/personal-loan-emi-calculator`, `/gst-calculator-18-percent`.

### 2.2 URL structure
- Calculator pages live at the root, hyphenated, no dates or IDs (`/emi-calculator`). Do not reuse `/t/`; it is reserved for the app deep-link share format.
- `/guides/<topic>` for explainers ("how-emi-is-calculated", "gst-slabs-2026"), each linking to its calculator.
- `/hi/emi-calculator` for Hindi, with hreflang pairs.
- Canonical tag on each page, `sitemap.xml`, `robots.txt`, submit in Google Search Console, and use HTTPS only (already behind Cloudflare/certbot).

### 2.3 Page template
H1 "EMI Calculator (Home, Car, Personal Loan)", a working JS calculator above the fold (works without sign-up, no popups), result table, 300-600 words of useful text (formula, example in lakhs, FAQ of 4-6 questions), related calculators, a clear Play CTA. Keep Core Web Vitals green; avoid interstitial install banners (Google penalises intrusive ones; use a small inline banner).

### 2.4 Schema markup (JSON-LD)
- `SoftwareApplication` (applicationCategory `FinanceApplication`, operatingSystem `ANDROID`, offers price 0 INR, url to Play). Add `aggregateRating` only when real ratings exist.
- `WebApplication` for the in-page calculator.
- `FAQPage` for the FAQ block (rich results are limited now, but it still helps comprehension).
- `BreadcrumbList` for `/guides/` pages.
Validate with Google Rich Results Test. Never mark up fake ratings.

### 2.5 Play CTA and deep link
- Button: `https://play.google.com/store/apps/details?id=<applicationId>&referrer=utm_source%3Dweb%26utm_medium%3Dseo%26utm_campaign%3Demi_page` (the referrer string lets Play Console and Firebase attribute installs per page; confirm the real applicationId in `app/build.gradle`).
- Use the app deep link for those who have it: the page's "Open in app" link points to `https://truecalc.klabs.in/t/emi?...` with the same inputs, which opens TrueCalc with numbers prefilled (check the exact `/t/` route names in the app).
- On Android show the Play badge; on desktop show a QR code to the same Play URL.
- Also add Google Play's `smart app banner`-like behaviour only through a small inline element, not a full-screen overlay.

### 2.6 Off-page
Listing in Google Business is not applicable. Get 3-5 honest backlinks: GitHub README (the app is open source), Product Hunt page, an Indie Hackers post, answers on Quora linking the relevant calculator page.

## 3. 30-day launch calendar

Rules of thumb for every item: disclose that you built it, lead with value, never ask for upvotes or ratings, never use multiple accounts, reply to every comment. Re-read the live rules before posting. Prerequisite (days 1-7): ship the improved listing and the first 3 web pages; fix any crashes (Vitals first, because early bad retention hurts more than low volume).

| Day | Channel | Action | Rule-compliance notes |
|---|---|---|---|
| 1 | Play Console (you do it) | Update title, short, full description, Hindi listing; a custom store listing for web traffic if available | Policy: no keyword stuffing or emoji in title |
| 2 | Website | Publish /emi-calculator, /gst-calculator, /fd-calculator with schema; submit sitemap in Search Console | Original text, no scraped content |
| 3 | Friends and family | Ask 20-30 real users to try it and rate honestly only if they like it | No incentives, no rating gating; Play bans incentivised reviews |
| 4 | GitHub | README with screenshots, Play badge and the website link; topics: android, emi-calculator, jetpack-compose | Open source; fine |
| 5 | Website | Publish /rd-calculator, /compound-interest-calculator, /reverse-gst-calculator | |
| 6 | Quora | Answer 2 real questions ("How is EMI calculated?") with the formula and a worked example; link the calculator page at the end | Quora allows linking your own work if disclosed; answer must stand alone |
| 7 | Play Console | Review early Vitals, Search terms; reply to any reviews | |
| 8 | Telegram/WhatsApp | Share with 2-3 groups you already belong to, after checking pinned rules, only if the admin allows tools | Do not mass-join groups to spam; skip groups that forbid links |
| 9 | Website | Publish /guides/gst-slabs-2026 and /guides/how-emi-is-calculated | |
| 10 | r/developersIndia | Post a "Show" style technical post (see 3.2), on the weekly/flaired thread if the sub requires one | Check their self-promotion rules (updated 2025); they have a defined process |
| 11-12 | Quora | 2 more answers (FD vs RD, reverse GST) | Same |
| 13 | Website | Publish BMI, percentage, discount pages | |
| 14 | Product Hunt | Prepare (do not launch yet): tagline, gallery, first comment | Launch yourself, no vote-trading |
| 15 | r/IndiaInvestments | Only if the Promotional Content thread is live: top-level comment (3.1). Otherwise skip | Top-level comment, answer questions, no DMs |
| 16 | r/personalfinanceindia | Only during the mod-announced weekly promotion window with the correct flair (3.1). Otherwise skip | Verify window is still active |
| 17 | Indie Hackers | Build-in-public post (3.3) | Their posts allow product mentions |
| 18-19 | Website | Hindi pages /hi/emi-calculator and /hi/gst-calculator | hreflang |
| 20 | Product Hunt | Launch (Tue-Thu, 12:01 AM PT) | No asking for upvotes in exchange for anything |
| 21 | Play Console | Check Search terms report; add 2-3 discovered phrases to the description | |
| 22 | Quora/Reddit | Answer organic questions in r/personalfinanceindia and r/IndiaInvestments without links unless asked | Answering is the allowed way to build credibility |
| 23-25 | Website | New tool-driven guide each week, e.g. "EMI on 50 lakh loan" with examples | |
| 26 | Telegram | Post once in an indie dev/Android group (3.4) | |
| 27 | LinkedIn/X | Personal post (3.5) | Own account, disclosure obvious |
| 28 | Play Console | In-app review prompt check (see section 4) | Use the Play In-App Review API only after a successful action; no gating |
| 29 | Retro | Review the metrics in section 4, pick the best channel to double down on | |
| 30 | Plan | Next 30 days: build SIP and income tax tools (highest-volume Indian finance queries), then relaunch with a "What's New" update | |

### 3.1 Reddit drafts (use only in the permitted thread/window)
Title/comment (r/IndiaInvestments Promotional Content thread, or the personalfinanceindia weekly window with the flair):
```
I built TrueCalc, a free, ad-free Android calculator for Indian money maths (EMI, GST, FD/RD, compound interest). I am the developer.

What is different: type "emi 25l 9% 20y" or "2500 + 18% gst" in search and it answers inline, understands lakh/crore, works offline, no sign-up, no ads. The code is open source on GitHub.

Play Store: <link>   Web version: truecalc.klabs.in/emi-calculator

Not investment advice, it only does arithmetic. Happy to take feature requests (SIP and new-regime tax calculators are next). Tell me what is wrong with it.
```
Compliance: disclosure in the first line, no "download now", no DMs, stay and reply.

### 3.2 r/developersIndia (technical angle)
```
Title: Built an Android calculator where search is the calculator (Kotlin, Compose, Hilt, Room). Open source
Body: I am a solo dev. Typing "emi 25l 9% 20y" in the search box evaluates a tiny query parser (normalising lakh/crore, typos via edit distance) before falling back to tool search. Share links reopen the app with the same numbers via App Links. Code: <GitHub>. Play: <link>. Looking for feedback on the parser design and any edge cases it gets wrong.
```
Compliance: use the sub's required flair/thread; lead with the technical content.

### 3.3 Indie Hackers
```
Title: Zero installs to first 100: my plan for an Indian calculator app with SEO + Play
Body: Honest numbers so far (installs, search impressions), what I changed in the listing (keywords first, Hindi listing), why I am building web calculator pages that link to the app, and what I would like feedback on. Link to the app at the end.
```
Post real numbers from Play Console, not invented ones.

### 3.4 Telegram/WhatsApp (only where links and tools are allowed)
```
Hi all, I am the developer of a small free calculator app (EMI, GST, FD/RD). It is ad-free and offline. If anyone wants to try it and tell me what is missing: <Play link>. Admins, please remove this if tool posts are not allowed here.
```
Post once per group. Never join groups only to post.

### 3.5 Product Hunt
```
Tagline (<=60): Type a question, get the answer. EMI, GST, FD for India
First comment: I made TrueCalc because Indian finance calculators are ad-heavy and slow. Type "emi 25l 9% 20y" ... (maker disclosure, link to web and Play, ask for feedback not votes).
```

### 3.6 Quora answer template
```
EMI = P x r x (1+r)^n / ((1+r)^n - 1), where P is principal, r monthly rate (annual/12/100), n months. Example: Rs 25 lakh at 9% for 20 years gives about Rs 22,492 a month. You can check your own numbers here: truecalc.klabs.in/emi-calculator (I built it; it is free).
```
Verify the example number with the real calculator before posting.

## 4. Metrics

Play Console (weekly)
- Acquisition: store listing visitors, installers, conversion rate (compare vs "similar apps" peer group); by source (Play search, explore, third-party referrers via the `referrer` UTM).
- Search terms report (Statistics > Acquisition > Search terms): which queries lead to installs; feed back into the description.
- Retention: Day 1/7/30 retention; target D1 >= 25%, D7 >= 10% (internal goals, not published benchmarks).
- Ratings: average, count, last-30-days average, response rate to reviews.
- Android Vitals: crash rate, ANR rate (stay below Play bad-behaviour thresholds), startup time.
- Uninstalls per installer and device or Android version of uninstalls.
- Listing experiments: A/B test the short description and the icon (min 7 days each).

Firebase / GA4
- Funnel: first_open -> first tool use -> second session within 7 days.
- Events (check which exist): tool_opened (tool id), calculation_completed, search_answer_shown, share_clicked, share_link_opened, pin_tool, history_viewed.
- Audiences: users with 3+ calculations; use for the in-app review prompt and for D7 retention analysis.
- Tool popularity ranking per tool: decide the next tool to build (SIP, income tax).
- Crashlytics: crash-free users >= 99.5%.
- Attribution: campaign/source from the Play referrer vs `web` pages, to see which web page produces installs.

Website
- Search Console: impressions, clicks, average position for "emi calculator", "gst calculator", etc.; index coverage; Core Web Vitals.
- Click-through to Play per page (outbound click event), and web-to-install conversion via the referrer.

Success checkpoints at day 30 (ambitious but plausible for a zero-start app)
- 3+ pages indexed with impressions; 100+ organic web clicks a week.
- 100-300 total installs, D7 retention >= 10%, 10+ genuine ratings, crash-free users >= 99.5%.
If installs stay near zero, the bottleneck is traffic, not listing wording; spend the time on pages and communities, not on more description tweaks.

## 5. Do-not list
No incentivised or purchased reviews/installs, no fake accounts or vote rings, no keyword spam or competitor names in the listing, no unrequested DMs, no repeated cross-posting, no claims of features that are not in the build, and no sharing of user data.

## Appendix: checks to run before using this file
- Character counts of every title/short string (use a script, not a count by eye).
- Confirm applicationId, GST tool features (CGST/SGST), the `/t/` route names, and that analytics event names exist in the code.
- Re-read the live subreddit rules and Play policy pages on the day of posting.
