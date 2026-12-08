# Smart Assistant: feasibility study

> December 2026. This is a desktop and web study only. Nothing here has run on the Galaxy M34 yet.
> It updates parts of [`README.md`](README.md); where the two disagree, this file is newer
> (see "Corrections to README.md").

## Verdict: GO WITH CONDITIONS

- **Go now:** build a deterministic parser that covers all 15 tools in `tools.json`. It is offline,
  adds about 0 MB, answers in under 1 ms and runs on every device. It can't make up a number, and
  most of it already exists (`domain/calc/QuickAnswers.kt`, which is already wired into `SearchScreen`).
- **Conditional, later:** Cactus Needle 3, as an optional model the user downloads. Add it only if
  (a) the desktop trial shows it fixes queries the parser misses, without wrong calls auto-running,
  and (b) the M34 shows p95 latency under 1 s and less than 100 MB extra RAM. Do not ship it in the
  APK: it would make a 4 MB app about 10 times bigger.
- **No-go:** Gemini Nano / ML Kit GenAI, because the M34 is not supported. Also no-go: a
  general-purpose LLM through llama.cpp or LiteRT-LM. These are hundreds of MB, slow on an
  Exynos 1280, and more than a calculator needs.

Your guess is **confirmed, with one change to the order.** The parser is the product. The model is a
fallback that runs only when the parser returns nothing, and its arguments must always be checked
against the query (grounding) and confirmed by the user, never run straight away.

## What already exists (this lowers the cost)

| Asset | State |
|---|---|
| `domain/calc/QuickAnswers.kt` (202 lines) | Regex parser for `x% of y`, three GST shapes, EMI (with k/lakh/crore), unit conversion and arithmetic. Returns `toolId` + `inputs` (the `restorationJson` keys) + the answer. It has unit tests. |
| `domain/calc/QuerySuggestions.kt`, `SearchScreen` `QuickAnswerCard` | Shows the answer in the UI and opens the tool already filled in |
| `domain/calc/*Calc.kt` | All the math is already in pure functions. The README step "pull the math out of the ViewModels" is **done**. |
| `core/ToolLink.kt` | `toolId` + inputs → deep link. Same contract the assistant needs. |
| `docs/smart-assistant/test_queries.jsonl` | 55 labelled queries. Use it as the acceptance test for both the parser and the model. |

By reading the code, the current `QuickAnswers` answers about 10 of the 50 tool queries in
`test_queries.jsonl`: most EMI queries, `15% of 2400`, `5 km in miles` and `30 celsius to fahrenheit`.
It misses queries like `add 18% gst to 5000` (word order) and `emi 1.2 crore 8.75 25 years` (no `%`
sign). It handles none of CI/SI/FD/RD/BMI/calorie/ideal weight/discount/split/age/dates. These
queries follow fixed patterns ("keyword + amount + rate + duration"), so a slot-filling parser
should reach **at least 90%** of them. That is an estimate; Phase 1 measures it with a JVM test.

## Findings

### Cactus Needle 3 (checked 2026-12-08)

| Item | Finding | Source |
|---|---|---|
| Model | Needle 3. 20 layers, **121M parameters** (70.8M of them in "Engram" lookup tables). Can be cut down to 2–20 layers (29M–121M). Text only; tool calls are constrained by a grammar built from the schemas. | HF `needle3/config.json`, cactuscompute.com/needle |
| Quantization | Shipped archive: 2-bit default, 4-bit embeddings, 8-bit KV cache and activations, group size 128. Local fine-tunes export at 4-bit. | config.json, llms.txt |
| File size | `needle3.cact` = **35.3 MB** (35,335,380 bytes, 20 layers). The website says "8–29 MB" for the 2-bit rungs; smaller rungs come from `cactus build --layers N`. | HF tree API |
| Engine (Android) | Release 4.2.2 has `android-arm64`, `android-armv7` and `android-riscv64`. Each contains a **static `libcactus.a` (3.46 MB for arm64)**, `cactus.h` and a `cactus` CLI binary (1.8 MB). **No AAR, no Kotlin SDK for Needle**: we write the JNI ourselves. | HF `Cactus-Compute/cactus/releases/4.2.2` |
| C API | `cactus_load(bytes,n)`, `cactus_init(system, tools_json, tool_index_path)`, `cactus_complete(text, pcm, samples, max_tokens, out, cap)`, `cactus_reset`, `cactus_set_threads`, `cactus_last_error`. | `cactus.h` 4.2.2 |
| Speed | No phone benchmarks are published. On a Raspberry Pi 5 the site gives decode at 400–4k tok/s and prefill at 1–10k tok/s. The example "peak RAM 28.5 MB" is illustrative only. | cactuscompute.com/needle |
| Tool count | **Needle 3 has no retrieval head.** The whole toolset goes into the prompt. The docs recommend **five tools or fewer** and warn that each extra tool adds a chance of picking the wrong one. We have **15**. | llms.txt ("Tools", "Environments") |
| Base accuracy | The vendor's own suites pass at ≥ 90% only after tuning to the tools. Fine-tuning adds 18–36 points. Local LoRA fine-tuning removes the calibrated confidence head; Cactus Platform fine-tunes (paid) keep it. | llms.txt, cactuscompute.com/needle |
| Grounding | `validation.ungrounded` flags numbers the request never states, so "25 lakh" has to be rewritten to `2500000` first (`normalize()`). | llms.txt |
| License | **Apache-2.0** for the engine (including the prebuilt binaries) and the `needle3` weights. Commercial use is fine; keep the LICENSE/NOTICE. (The old `Cactus-Compute/needle` v1 repo is MIT.) | github.com/cactus-compute/cactus, HF `needle3` |
| Telemetry | Documented for the **Python package** only (`CACTUS_TELEMETRY=0` / `DO_NOT_TRACK=1`). Unknown for the static lib: test it (see M34 tests). | llms.txt |
| Delivery | The engine is code, so it must go in the APK (`.so`). The weights can be downloaded. | |

### Size impact on TrueCalc

| Item | Size |
|---|---|
| Current `app-github-release.apk` | 4.0 MB |
| + JNI `.so` (arm64 only) | about +1.5–3.5 MB (static lib 3.46 MB before linking and stripping; estimate) |
| + `needle3.cact` bundled (20 layers) | +35 MB → about a 40 MB APK. **Don't do this.** |
| + a smaller downloaded rung (e.g. 8 layers) | 0 MB in the APK; the download is probably 10–15 MB (to be measured) |

Delivery options: **Play flavor**: an on-demand Play Asset Delivery pack. Packs are up to 1.5 GB
each (4 GB in total for on-demand and fast-follow). **GitHub flavor**: PAD isn't available, so
download from a GitHub release or HF over HTTPS and check a SHA-256 pinned in code
(the app already has `INTERNET`). Both: download only when the user turns the feature on, and stay
offline after that.

### Alternatives

| Option | M34 (Exynos 1280, 6/8 GB) | Size | Verdict |
|---|---|---|---|
| **Rule-based parser** (QuickAnswers + `normalize()` + slot regexes) | Every device, < 1 ms | ~0 MB | **Primary** |
| Needle 3 via the `cactus` static lib | Should work (arm64 CPU, no GPU/NPU needed); latency unknown | 10–35 MB weights + ~2–3 MB `.so` | Optional fallback, gated |
| ML Kit GenAI Prompt API (Gemini Nano) | **Not supported.** Samsung support is the S25/S26, Z Fold/Flip 7–8, Tab S12 only. Foreground only, per-app battery quota. | 0 (system model) | No-go for this app's users |
| MediaPipe LLM Inference | **Maintenance-only**; Google points to LiteRT-LM | — | No-go |
| LiteRT-LM + FunctionGemma-270M | Probably works on CPU; roughly 10× Needle's size (~250–300 MB at int8; not measured) | large | Only if Needle fails the gate (README fallback) |
| llama.cpp + a small GGUF model (e.g. Qwen3-0.6B Q4, ~400 MB) | Works but slow to start; we'd maintain the NDK build | 400 MB+ | No-go: too big for a 4 MB calculator |

## Recommended architecture

```
query ─► QueryNormalizer (port of spike.py normalize(): lakh/crore/k, ₹, 2,00,000, ft/in)
      ─► IntentParser  (deterministic: intent keywords → tool, typed slot extractors → args)
            │  match ──────────────────────────────► ToolCall(source = PARSER)
            │  no match + model installed + enabled
            ▼
         NeedleEngine (optional, JNI, toolset ≤ 5 picked by keyword pre-filter)
            │  call + every number grounded in the normalized text
            ▼
         ToolCall(source = MODEL) ──► always "Did you mean …?" confirm card
            │  empty / ungrounded ─► normal search results
ToolCall ─► ToolDispatcher → domain/calc/*Calc → QuickAnswerCard → ToolLink / Route(restorationJson)
```

- **The parser output is the same `QuickAnswer` type that exists today** (`toolId`, `inputs` keyed like
  `restorationJson`). The UI, history and deep links need no new contract.
- Slot extractors: `money` (with lakh/crore/k), `percent` (`%`, `percent`, `pc`, `p.a.`),
  `duration` (y/m/q/w + unit), `weight` (kg/lb), `height` (cm/ft-in), `age`, `gender`, `activity`,
  `frequency` (monthly/quarterly/half-yearly/yearly), `date` (ISO), `people`. The intent is chosen by
  keyword score (`emi|loan`, `ci|compound`, `si|simple`, `fd`, `rd|recurring`, `bmi`, `calorie`,
  `ideal|healthy weight`, `gst`, `off|discount|mrp`, `split`, `old|age|born`, `days between|after`).
  A tool is answered only when all its required slots are filled; otherwise return null (refuse).
- To handle "X and also Y", split on ` and (also)? ` and parse each half.
- To use the model with 15 tools, send it only the ≤ 5 tools whose keywords score highest, as the
  docs advise. Needle 3's `triggers` regexes can reuse the parser's intent keywords.

## Phased plan

| Phase | Work | Effort | Exit criteria |
|---|---|---|---|
| **1. Parser** | Port `normalize()` to `core/QueryNormalizer.kt`. Grow `QuickAnswers` into a slot-filling `IntentParser` for all 15 tools (split into per-tool files if it passes ~400 lines). Add a JVM test that reads `docs/smart-assistant/test_queries.jsonl` and scores it with the same rules as `spike.py`. | 3–4 days | ≥ 90% of tool queries correct, 5/5 refusals, 0 wrong-tool answers. Runs in `./gradlew test`, no device needed. |
| **2. UX** | "Ask" mode in search: the card shows the understood inputs as editable chips, with "Open in calculator". Log to History. Analytics counts matched, missed and refused queries, **never the text**. Add 30+ Hinglish/typo queries to the test set. | 2 days | Feature ships offline at +0 MB. |
| **3. Model gate (desktop)** | Rerun `spike.py` with the **renamed** package (`pip install cactus-compute`; see Corrections) on (a) the full set and (b) the parser's misses only, with full tools and with ≤ 5 pre-filtered tools, at 20, 12 and 8 layers. | 1 day | Needle fixes ≥ 50% of the parser's misses with 0 confident wrong calls. Otherwise **stop here**. |
| **4. M34 smoke test** | `adb push` the `cactus` CLI + `.cact` + `tools.json` to `/data/local/tmp` and measure (see below). | 0.5 day | p95 < 1 s, RSS < 100 MB, no network traffic. |
| **5. Integration** | NDK/CMake, JNI over `cactus.h`, `NeedleEngine` singleton (Mutex, lazy load, `Dispatchers.Default`), Settings toggle, on-demand download (PAD for the play flavor, HTTPS + SHA-256 for the github flavor), 16 KB alignment, ProGuard keep rules. | 4–6 days | Instrumented test on the M34 with the parser + model reaching ≥ 95%. |
| 6. Fine-tune (optional) | Platform fine-tune (keeps the confidence head) on 300–1,000 examples generated from the parser's grammar. | 2–3 days + platform cost | Smallest rung that passes Phase 3 again |
| 7. Voice (optional) | Whistle STT on the same engine → parser. | 3 days | |

**Total:** 5–6 days for a useful assistant with no model (Phases 1–2). Another 6–8 days if the
model passes its gates (Phases 3–5).

## Risks

| Risk | Severity | Mitigation |
|---|---|---|
| Needle 3 with 15 tools in the prompt picks the wrong tool, and the prompt makes prefill slow (tools.json is ~11 KB, about 3k tokens, which is more than its 1,024-token sliding window) | High | Pre-filter to ≤ 5 tools; measure prefill on the M34; check whether `cactus_init` caches the tool prompt |
| Base Needle fails the gate without fine-tuning (as the vendor's own suites show) | High | The parser ships anyway; the model is optional; fine-tuning is Phase 6 |
| A wrong number reaches a financial result | High | Parser: refuse when a required slot is missing. Model: grounding check in Kotlin + always confirm. Math always comes from `domain/calc`. |
| The static lib needs extra runtime libs (`c++_shared`, OpenMP) or isn't 16 KB-page compatible | Medium | Check with `llvm-nm` / `llvm-readelf -l`; link with `-Wl,-z,max-page-size=16384`; Play requires 16 KB support for targetSdk 35+ |
| Engine telemetry in the native build | Medium | Watch the network during the smoke test; set `CACTUS_TELEMETRY=0`/`DO_NOT_TRACK=1` through `Os.setenv` before `System.loadLibrary` |
| The vendor changes fast (repo moved, package/CLI/API renamed since October 2026) | Medium | Pin the engine version (4.2.2) and the weights' SHA-256; vendor the `.a` + header |
| The parser becomes a large regex file that's hard to maintain | Low | One file per tool + a shared slot lexer; the JSONL test protects against regressions |
| Hinglish / Indian phrasing ("2.5 ka 18 percent") | Low–Medium | Add Hinglish words to the parser; Needle has no documented Hindi support |

## What must be tested on the Galaxy M34

1. **The engine runs at all:** `adb push cactus needle3.cact tools.json /data/local/tmp` and run the
   CLI. Confirm arm64 works and note any missing `.so`.
2. **Latency:** p50/p95 for the first query after load (cold), the following queries (warm), and the
   load time (reading 35 MB). Try 20, 12 and 8 layers, with all 15 tools and with ≤ 5 tools, and
   `cactus_set_threads` at 2 (the A78 cores), 4 and 8.
3. **Memory:** RSS via `dumpsys meminfo` / `/proc/<pid>/status` during inference. The app must
   survive backgrounding without OOM on the 6 GB model.
4. **Heat and battery:** 50 queries in a row. Check that it doesn't throttle and that each query
   stays under 1 s.
5. **Network:** confirm no outbound traffic from the native lib (airplane mode + proxy/`tcpdump`).
6. **Accuracy on the device:** an instrumented test over `test_queries.jsonl` matches the desktop
   results (2-bit math is the same on ARM).
7. **App size and install:** compare APK/AAB sizes before and after; the PAD on-demand pack
   downloads and resumes on a slow network; the 16 KB page-size check passes.
8. **Parser only (Phases 1–2):** typing feels instant in search; the result card opens each
   calculator already filled in.

## Corrections to README.md (found during this study)

- The repo moved: `cactus-compute/needle` → `cactus-compute/cactus`. The pip package is now
  `cactus-compute` (not `cactus-needle`), and the CLI is `cactus` (`cactus download`,
  `cactus build --layers N --platform …`), not `needle`.
- The C API is `cactus_*` (`cactus_load`, `cactus_init(system, tools, tool_index_path)`, `cactus_complete`),
  not `needle_*`. The library is `libcactus.a`. `spike.py` must be updated before Phase 3.
- **Needle 3 has no tool-retrieval head**; that was Needle 2. The "top 5 per turn" line in the README is wrong for Needle 3.
- The telemetry variable is `CACTUS_TELEMETRY=0` (not `NEEDLE_TELEMETRY`).
- `needle3.cact` (20 layers) is 35.3 MB, not ≤ 29 MB.
- The "pull math out of ViewModels" step is already done (`domain/calc/*Calc.kt`).

## Sources

- Cactus engine and docs: <https://github.com/cactus-compute/cactus> (`llms.txt`, Apache-2.0)
- Needle 3 weights and config: <https://huggingface.co/Cactus-Compute/needle3>
- Engine binaries 4.2.2 (Android folders): <https://huggingface.co/Cactus-Compute/cactus/tree/main/releases/4.2.2>
- Needle overview, benchmarks and platforms: <https://cactuscompute.com/needle>
- Old repo notice: <https://github.com/cactus-compute/needle>
- ML Kit GenAI device support: <https://developers.google.com/ml-kit/genai>
- Prompt API alpha: <https://android-developers.googleblog.com/2025/10/ml-kit-genai-prompt-api-alpha-release.html>
- MediaPipe LLM Inference → LiteRT-LM: <https://developers.google.com/edge/mediapipe/solutions/genai/llm_inference/android>
- Play Asset Delivery: <https://developer.android.com/guide/playcore/asset-delivery>, size limits <https://support.google.com/googleplay/android-developer/answer/9859372>
