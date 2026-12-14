# TrueCalc ASO plan (Play, India)

Status: plan and drafts only. Nothing here has been entered in Play Console, posted, committed or pushed.
Date: 2026-12-08. Builds on `ORGANIC_GROWTH.md` and `POSITIONING.md`; current live copy is in `docs/store-listing/` (title, short, full description, 6 screenshots) and `app/play/icon-512.png` (dark rounded tile, calculator glyph, yellow "=" key).

## 0. Policy rules that constrain every string below

Sources read 2026-12-08:
- Metadata policy: https://support.google.com/googleplay/android-developer/answer/9898842
- Graphic asset specs: https://support.google.com/googleplay/android-developer/answer/9866151
- Store listing experiments: https://support.google.com/googleplay/android-developer/answer/6227309

| Rule (as stated by Google) | What we do |
|---|---|
| Title 30 chars max; no emojis, emoticons or repeated special characters; avoid ALL CAPS unless brand | Plain words, one "&" or comma, no emoji |
| "Avoid using repetitive or unrelated keywords"; no special characters or caps to manipulate ranking | Each keyword at most 3-4 times in the description, only for tools that exist |
| No text or images indicating store performance or ranking ("#1", "App of the year", "Popular"); no "best ever" style claims | No "best", "#1", "top", "most accurate" anywhere, including screenshots |
| No price or promo text ("Free", "Sale"); none suggesting Play programs ("New", "Editor's choice") | Say "ad-free" and "no sign-up" (features), never "Free" or "New" in graphics or title. "Free" is also on the graphics do-not list |
| Title and description must accurately describe functionality; screenshots must reflect actual experience | v-next copy is held back until each feature is live in the production track |
| No unattributed or anonymous testimonials in the description | No review quotes until attributed and real; prefer none |
| Description should be succinct, no excessive length or repetition | Keep full description near 2,500 to 3,200 of the 4,000 characters |
| Screenshots: 2 to 8, PNG or JPEG, no alpha, each side 320 to 3,840 px, long side at most 2.3x short; taglines optional and under about 20% of the image; no promo wording or calls to action ("Download now") | Captions are descriptive; check the 20% rule on every frame |
| Feature graphic 1024x500 JPEG or 24-bit PNG, no alpha; keep key elements away from edges; no ranking, award, testimonial, price or time-sensitive text | Brand plus one descriptive line |
| Alt text per graphic, 140 chars max, not starting "photo of" or "image of" | Written in section 2 |
| Recommendation eligibility: at least 4 screenshots at 1080 px minimum | Export at 1080x1920 or larger |

Hindi note: Play counts characters; the lengths below are Unicode code points from a script (Python `len`). Paste into Play Console and confirm its counter before saving, since combining marks may count differently.

## 1. Release-gated listing versions

Gate rule: a claim ships in the listing only after the feature is in the **production** track (not internal or closed testing). Update the listing the same day the staged rollout reaches 100%, or earlier only for features already live.

All lengths below were produced by a script run on 2026-12-08.

### 1.1 v-now (claims only what shipped: 16 tools, search that calculates, share link/image, no ads, offline)

| Field | en-IN | Chars |
|---|---|---|
| Title | `EMI & GST Calculator: TrueCalc` | 30 |
| Short | `EMI, GST, FD, RD calculators. Type "emi 25l 9% 20y", get answers. Ad-free.` | 74 |

| Field | hi-IN | Chars |
|---|---|---|
| Title | `EMI और GST कैलकुलेटर: TrueCalc` | 30 |
| Short | `EMI, GST, FD, RD कैलकुलेटर। लिखकर पूछें, जवाब पाएं। बिना विज्ञापन` | 65 |

Why change the title: the current `TrueCalc: EMI & GST Calculator` spends the first slot on the brand. Keywords-first is the common ASO practice (vendor blogs, not Google). Tradeoff: brand-name searches still match via the developer name and the title suffix. Because the app has almost no installs, brand search is negligible today.

Is "Type emi 25l 9% 20y" in v-now legitimate? Yes: the current store copy already lists it as a shipped search query. Re-verify on the production build before submitting, since the "Ask" box is a different surface.

Full description en-IN v-now: use `docs/store-listing/full-description.txt` unchanged, with two edits.
1. First paragraph: replace "16 everyday tools" only if the tool count changes; otherwise keep.
2. Add `lakh and crore` once in the finance section ("Understands lakh and crore: 25l, 1.2cr") only after confirming the parser accepts it on the production build.

Full description hi-IN v-now (about 1,100 chars; have a native speaker review before use):
```
TrueCalc एक तेज़, बिना विज्ञापन वाला कैलकुलेटर ऐप है, जिसमें पैसे, सेहत और रोज़ के हिसाब के 16 टूल हैं। सर्च बॉक्स में "18% of 2500" या "emi 25l 9% 20y" लिखें और जवाब तुरंत पाएं, ऑफ़लाइन भी।

सर्च जो हिसाब लगाता है
• "2500 + 18% gst" या "5 km to mi" जैसे सवाल लिखें
• जवाब सीधे दिखता है, फिर पूरा टूल खोलें
• टाइप करते समय सुझाव, हर सुझाव के साथ जवाब

फ़ाइनेंस कैलकुलेटर
• EMI कैलकुलेटर: होम, कार और पर्सनल लोन की मासिक EMI, प्रोसेसिंग फ़ीस, स्टैम्प ड्यूटी और दूसरे शुल्कों के साथ
• चक्रवृद्धि ब्याज (कंपाउंड इंटरेस्ट) और साधारण ब्याज
• FD कैलकुलेटर: मैच्योरिटी राशि और ब्याज
• RD कैलकुलेटर: मासिक जमा और मैच्योरिटी

रोज़ के टूल
• GST कैलकुलेटर: नए 5%, 18% और 40% स्लैब या अपनी दर से GST जोड़ें या हटाएं
• प्रतिशत, डिस्काउंट, बिल बांटना और टिप, उम्र, तारीख़, यूनिट कन्वर्टर और बेसिक कैलकुलेटर

सेहत
• BMI, कैलोरी (BMR) और आदर्श वज़न

खास बातें
• पसंदीदा टूल होम स्क्रीन पर पिन करें
• नतीजा लिंक या इमेज के रूप में शेयर करें; लिंक उन्हीं नंबरों के साथ TrueCalc खोलता है
• पिछली गणनाओं की हिस्ट्री, लाइट और डार्क थीम
• पूरी तरह ऑफ़लाइन। कोई विज्ञापन नहीं, कोई साइन-अप नहीं

भारत में बना, लाख, करोड़, GST और EMI के रोज़ के हिसाब के लिए।
```

### 1.2 v-next (publish only when each item below is live in production)

Gate table:

| Claim | Gate | If not live, drop this text |
|---|---|---|
| EMI prepayment | Prepayment mode in the EMI tool in production | "EMI prepayment", "interest saved" |
| SIP and step-up SIP | SIP tool id in the tool list and in search | "SIP", "step-up" everywhere, incl. title |
| "Ask" box (offline natural language) | Production build answers typed queries offline | "Ask" wording; keep "Type ..." wording from v-now |
| Share as image | Already shipped per v-now; the new polished card is not a new claim | n/a |
| In-app review prompt | Not a listing claim | n/a |
| Web calculator pages | Website, not a listing claim; link it in the description and developer contact | n/a |

| Field | en-IN | Chars |
|---|---|---|
| Title | `EMI, SIP & GST Calculator` | 25 |
| Short | `Ask "emi 25l 9% 20y" offline. EMI prepayment, SIP, GST, FD. Ad-free.` | 68 |

| Field | hi-IN | Chars |
|---|---|---|
| Title | `EMI, SIP, GST कैलकुलेटर` | 23 |
| Short | `EMI प्रीपेमेंट, SIP, GST, FD कैलकुलेटर। लिखकर पूछें। बिना विज्ञापन` | 66 |

Partial gating fallbacks (pick the matching row, all counted by script):
- SIP not shipped, prepayment shipped: title `EMI & GST Calculator: TrueCalc` (30); short `Ask "emi 25l 9% 20y" offline. EMI prepayment, GST, FD, RD. Ad-free.` (67).
- Ask box not shipped: short `Type "emi 25l 9% 20y". EMI prepayment, SIP, GST, FD. Ad-free, offline.` (70).

The v-next title drops the brand name to fit three keywords. TrueCalc still appears via the developer name and icon. If brand recall matters more later, `EMI & SIP Calculator: TrueCalc` is 30 characters but drops GST, so test it (section 4) rather than switching.

Full description en-IN v-next (about 3,000 of 4,000 chars):
```
TrueCalc is an ad-free calculator app for everyday Indian money maths. Ask a question in plain words, such as "emi 25l 9% 20y", "sip 10k 12% 15y" or "2500 + 18% gst", and get the answer on the spot. It works offline, with no sign-up.

ASK, DON'T TAP
• Type "emi 25l 9% 20y" and read the monthly EMI, total interest and total payment
• Understands lakh and crore shorthand: 25l, 1.2cr
• Open any answer in the full tool with your numbers already filled in
• Finds tools even with typos: "intrest" finds Compound Interest

LOAN AND EMI
• EMI calculator for home, car and personal loans, with processing fee, stamp duty and other charges
• Prepayment: add a lump sum or extra monthly payment, then see interest saved and the new tenure or EMI
• Total interest, total payment and a full amortisation schedule

SIP AND SAVINGS
• SIP calculator with step-up SIP: invested amount, estimated returns and final value
• Fixed Deposit (FD) maturity amount and interest earned
• Recurring Deposit (RD) maturity value
• Compound interest (daily to yearly compounding) and simple interest
Returns shown are estimates from the rate you enter. They are not guaranteed and not investment advice.

GST
• Add or remove GST with the 5%, 18% and 40% slabs, or any custom rate

EVERYDAY TOOLS
Percentage, discount, split bill and tip, age, date, unit converter and a clean basic calculator.

HEALTH
BMI, calorie (BMR) and ideal weight calculators.

BUILT FOR SPEED AND TRUST
• Pin favourite tools; long-press the app icon for search and recent tools
• Share any result as a link or an image; the link reopens TrueCalc with the same numbers
• History of past calculations, light and dark themes
• No ads, no account, works fully offline

Web version and feedback: truecalc.klabs.in
Made in India, for lakhs, crores, GST and EMIs.
```
Keyword counts to keep: "EMI" about 6, "SIP" about 4, "GST" about 4, "calculator" about 6. Confirm "prepayment" wording matches the shipped UI labels and that `sip 10k 12% 15y` parses on the build.

Full description hi-IN v-next: translate the block above, reusing the v-now Hindi sections, adding `EMI प्रीपेमेंट`, `SIP और स्टेप-अप SIP`, `"पूछें"`, plus the disclaimer "रिटर्न अनुमान हैं, गारंटी नहीं।" Native review required. Hinglish words people type (verify with Search terms before use): "emi calculator", "gst calculator", "sip calculator", "byaj", "loan kist".

## 2. Screenshot storyboard and feature graphic

Existing set in `docs/store-listing/screenshots/` has 6 frames made by `frame.py`. Plan: 8 frames (the Play maximum). Order matters because only the first 2 to 3 show in search results without scrolling. Each caption is at most 6 words, descriptive, no promo wording or CTA. Capture on the Samsung M34 at 1080x2340 or larger in light theme for frames 1 to 5 and dark for 6 (shows theme), using realistic Indian numbers. Add alt text of 140 chars or less per frame.

| # | Caption (max 6 words) | Words | Screen to capture | Available |
|---|---|---|---|---|
| 1 | Type a question, get answers | 5 | Home search with `emi 25l 9% 20y` typed, the inline EMI answer visible. v-next: the Ask box | v-now (re-shoot with Ask box in v-next) |
| 2 | Home loan EMI with full breakup | 5 | EMI tool: Rs 25 lakh, 9%, 20 years, EMI hero, interest vs principal | v-now |
| 3 | Prepay and see interest saved | 5 | EMI prepayment result: interest saved, new tenure | v-next |
| 4 | SIP and step-up SIP | 4 | SIP tool: Rs 10,000 per month, 12%, 15 years, result chart | v-next |
| 5 | Add or remove GST instantly | 5 | GST tool, 18% slab, reverse GST toggle, price Rs 2,500 | v-now |
| 6 | FD and RD maturity in seconds | 5 | FD tool result with maturity and interest earned | v-now |
| 7 | Share results as a clean image | 6 | The share-as-image card preview over the share sheet | v-now (re-shoot for the polished card) |
| 8 | Ad-free, offline, no sign-up | 5 | Dark theme home with tool grid and pinned favourites | v-now |

Interim set before v-next ships: use frames 1, 2, 5, 6, 7, 8 and two of the existing frames (everyday tool, health) so no frame shows an unshipped feature. Do not show frames 3 or 4 until the tools are in production (policy: screenshots must reflect the real experience).

Frame style: dark text panel under the phone mockup, caption in the app's accent yellow on dark (matches the icon), caption height under 20% of the frame, font at least 48 px on 1080 px width. No device brand logos, no price, no "New" badges.

Feature graphic (1024x500, 24-bit PNG, no alpha): left half, the dark icon tile and wordmark "TrueCalc" with one line "Ask for it. Get the answer." on the dark background; right half, a phone mockup with the search box showing `emi 25l 9% 20y` and its answer. Keep the logo and text in the central safe area, no price, no "Free", no award wording. Alt text: `TrueCalc app showing a typed EMI question and its instant answer on a dark background`. Concept for v-now: replace the tagline with "EMI, GST, FD and more, ad-free".

## 3. Keyword tracking and reading Search terms

Volumes below are unverified (no free India data found); fill the "Rank/impr" columns from your own data. Track weekly on Monday, same device and country (India), logged out of personalisation where possible, either manually in Play search or with a free tier of a tracker. Do not buy installs or use rank-boosting services (policy).

| Keyword | Tier | In title | In short | Gate | Rank wk0 | Rank now | Impr/wk (Console) |
|---|---|---|---|---|---|---|---|
| emi calculator | head | Yes | Yes | now | | | |
| gst calculator | head | Yes | Yes | now | | | |
| home loan emi calculator | mid | No | No (description) | now | | | |
| loan calculator | mid | No | No | now | | | |
| fd calculator / fixed deposit calculator | mid | No | Yes (FD) | now | | | |
| rd calculator | mid | No | Yes (RD) | now | | | |
| reverse gst calculator | long | No | No | now | | | |
| compound interest calculator | mid | No | No | now | | | |
| percentage calculator / discount calculator | mid | No | No | now | | | |
| offline calculator / ad free calculator | long | No | Yes | now | | | |
| lakh crore calculator | long | No | No | now (after parser check) | | | |
| sip calculator | head | v-next | v-next | SIP shipped | | | |
| step up sip calculator | long | No | No | SIP shipped | | | |
| emi prepayment calculator / loan prepayment calculator | long | No | v-next | prepayment shipped | | | |
| emi calculator hindi / ईएमआई कैलकुलेटर | hi | hi title | hi short | hi-IN live | | | |

Reading Play Console > Statistics > Acquisition > Search terms (path may vary; Google has changed navigation, check the live UI):
1. Use the "Search terms" view of the Store listing acquisition report, set Country = India, date range = last 28 days, compare to the previous 28.
2. Columns to read: visitors by search term, installers, conversion rate. Terms are shown only above a privacy threshold, so a new app may see few or none for weeks. That is normal, not a bug.
3. Triage:
   - High visitors, low conversion: the term brings people the listing does not satisfy. Fix screenshots 1 to 3 or the short description, not the keyword.
   - Terms you did not target but that convert: add once to the description (naturally), once to the Hindi listing if Hindi.
   - Targeted term with zero visitors after 4 weeks: low volume or no rank. Move effort to the web page for that term.
   - Brand term visitors rising: word of mouth or web CTA is working.
4. Change only 1 to 2 listing fields at a time so a ranking change can be attributed (ranking changes lag by days to weeks).
5. Pair with Search Console on truecalc.klabs.in: web impressions show real query demand even when Play shows no data.

## 4. Store listing experiment plan

Facts from Google (see source above): default graphics experiments test icon, feature graphic and screenshots and only one can run at a time; localized experiments (up to 5 at once) can also test descriptions, shown only to users in the chosen language; up to 2 variants; Play estimates the time and installs needed and ends automatically at 6 months. The page gives no fixed minimum duration.

Practical rules:
- One variable per experiment. Do not run an icon test while a screenshot test changes the page. The tool cannot run two default graphic tests at once, so serialise.
- Run at least 7 full days (a whole weekly cycle) and until Play reports a result at its set confidence level or at least 1,000 listing visitors per arm, whichever is later. If Play's estimate says months at our traffic, test only high-contrast changes or skip.
- Split 50/50 with one variant.
- Success metric: first-time installers per listing visitor (conversion). Guardrail: day-1 retention of installers in the variant (check in the retention report afterwards); do not ship a variant that lifts installs but attracts the wrong users (clickbait).
- A "draw" is a valid result. Keep the control and move on.
- Do not run during the first 48 hours after a release rollout or an upgrade to the title (confounds).
- Hold back the test if listing visitors per week are under about 200; in that case wait for web traffic to grow, as ORGANIC_GROWTH.md says the bottleneck is traffic.

| # | Test (localized or default) | Control | Variant | Hypothesis | Earliest start |
|---|---|---|---|---|---|
| E1 | Screenshots (default) | Current 6 frames | Frame 1 = Ask box answer; reordered, captions from section 2 | Showing the differentiator first lifts conversion | After v-next gate or week 2 with v-now frames |
| E2 | Short description (localized en-IN) | v-now short | `Ask ...` / benefit-led alternative | Concrete example query beats a feature list | Week 3 |
| E3 | Icon (default) | Current dark tile | Variant with larger "=" key or a brighter accent tile | Higher contrast stands out in a list of dark and blue finance icons | Week 5, only if visitors justify |
| E4 | Feature graphic (default) | Concept A (search shot) | Concept B (tool grid) | Low priority; the graphic shows mostly on the listing page, not in search | Week 7, optional |
| E5 | Short description (localized hi-IN) | Hindi v-now short | Hinglish phrasing | Only if hi-IN visitors are material | Week 8, optional |

## 5. Eight-week ASO checklist (tied to releases)

Assumes: week 1 starts after sign-off of this plan. Release names: R1 = review prompt + share-as-image polish (smallest), R2 = EMI prepayment + SIP/step-up, R3 = Ask box. Reorder weeks if releases move; the gates in section 1.2 decide the listing, not the calendar.

| Week | Release / product | ASO actions (you do these, nothing is automated) |
|---|---|---|
| 1 | R1 in internal test | Record baseline: impressions, visitors, installs, conversion, ratings, keyword ranks (section 3 table). Save current listing text and screenshots as a backup. Publish v-now en-IN title and short. Add the hi-IN listing (v-now). |
| 2 | R1 to production, staged | Re-shoot frames 1, 2, 7 with the polished share card; upload the interim 6-8 frame set. Start experiment E1 (v-now frames) only if weekly visitors are enough, else defer. Reply to every review. |
| 3 | R2 in closed testing | Check Search terms (first reliable window is about 28 days). Start E2 (short description). Add `https://truecalc.klabs.in` links to the description and developer website. |
| 4 | R2 to production at 100% | Gate check: prepayment and SIP live. Publish v-next (title, short, description, en-IN and hi-IN; fallbacks if a gate fails). Add frames 3 and 4. Re-baseline ranks. Sync `docs/store-listing/` with whatever you publish. |
| 5 | R3 in closed testing | Read E2 result; keep or revert. Add new SIP and prepayment queries from Search terms to the description. Start E3 (icon) only if visitors support it. Web pages for SIP and prepayment live and linked. |
| 6 | R3 to production | Gate check: Ask box answers offline. Reword the first description paragraph and short to "Ask ..." if not already. Replace frame 1 with the Ask box capture. Run E1 on the Ask-first frame order. |
| 7 | Bug-fix release if needed | Check Android vitals (crash and ANR rate) and uninstalls by version; vitals hurt ranking and conversion. Optional feature graphic test E4. Prompt-based reviews: confirm the review prompt shows only after a successful action, no rating gating. |
| 8 | Retro | Compare week 1 vs week 8: impressions, visitors, conversion, installs, D1/D7 retention, rating count and recency, keyword ranks. Decide: next 2 tools (income tax, PPF), further languages (Tamil, Telugu, Marathi, Bengali only after native review), and which experiments to repeat. |

Every week, in 15 minutes: refresh keyword ranks, read new reviews and reply, scan Search terms, check Android vitals, log changes with dates in a changelog so rank moves can be explained.

## 6. Open items to verify before use

- Re-count every string with a script after any edit; use the Play Console counter as the final check (Hindi especially).
- Confirm each v-next claim on the production build (prepayment labels, SIP tool, Ask box offline, lakh/crore parsing).
- Confirm current Search terms and experiment UI locations in Play Console; Google renames menus.
- Policy pages change; re-read the metadata policy on the day of any submission.
- Vendor ASO blogs cited in `ORGANIC_GROWTH.md` are not official ranking facts; treat ranking weights as unverified.
