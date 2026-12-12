# Phase 09 plan 09-01 · SKU baseline

## Scope and frozen benchmark

- Base SHA: `7f6cece5e0e8b84a404eeb873efe311921c059da`.
- Branch: `codex/phase-09-01-sku-baseline`.
- Pre-score benchmark freeze commits: `9fe1c520e5398a71bbe84f3cc2442a99a4e03122` (matcher and v1 fixture) and `1a361746f16083444dbb5ff2259476ae99ed3f28` (v1.1 adds the same-product 500 g / 1 kg atta pair). Separate train-only curation commit: `e745a3583bbfcbbaa059f60d6f5f28c4de0f4760` (pack-qualified examples; does not change benchmark scoring inputs).
- Holdout version/date: `1.1` / `2026-12-12`; 30 fictional cases, IDs `hold-001` through `hold-030`; canonical UTF-8 row serialization SHA-256: `63a0d2920d323d0ae0eea3dc3225d2646df765ec52b8fb94d67a83d40f629d37`.
- Frozen candidates: 16 fictional SKUs, including same-product rice 1 kg / 5 kg, Assam tea 250 g / 500 g, and whole-wheat atta 500 g / 1 kg / 2 kg pairs. Frozen normalization: lowercase with `Locale.ROOT`, Unicode NFKC, preserve letters/marks/numbers, replace other characters with spaces, collapse whitespace. Similarity: cosine over character 2- and 3-gram counts with two-space boundary padding. Accept only at score `>= 0.30` and top/runner-up margin `>= 0.035`; otherwise abstain. No post-score tuning.
- Labels and intentional abstentions are in `SupplierSkuHoldout.kt`. The hard subgroup is the rows marked `hard=true`: 25 cases (24 labeled SKU rows and one expected abstention). Train-only examples are separately declared with disjoint `train-*` IDs, pack sizes, and never passed to the score function. Baseline aliases are an explicit empty map; no Adaption export was used.

## Baseline result

Compiled the assigned production matcher, alias source, fixtures, and test with Kotlin compiler 2.4.21 targeting JVM 11 on JDK 17, then ran JUnit 4.13.2 `org.junit.runner.JUnitCore com.example.SupplierSkuMatcherTest`. **4 tests passed.** The holdout hash assertion passed.

- SKU top-1: **10 / 29** labeled cases. The intentionally abstained row is excluded from this denominator.
- Abstentions: **19 / 30** total; **1 / 1** expected abstention and **18 / 29** unexpected abstentions.
- Overall decision accuracy, crediting the expected abstention: **11 / 30**.
- Hard subgroup: **9 / 24** top-1 SKU matches; **14 / 24** unexpected abstentions, plus the one expected abstention among 25 hard rows.
- One incorrect accepted result: `hold-012` (“गुड़ 500 gram”) matched `sku_chai_500g`. Hard holdout abstentions include `hold-001`, `002`, `006`, `008`, `011`, `014`, `015`, `017`, `018`, `023`, `024`, `026`, `029`, and `030`.

The benchmark's first printed run also showed all individual raw outcomes and score/margin values. Its JUnit test records those rows to standard output and reports the aggregate counts above. This is a weak baseline for informal spellings and Devanagari; it should remain the comparison point for reviewed alias additions.

## Android build gate and handoff

The orchestrator ran the full command `./gradlew :app:assembleDebug :app:testDebugUnitTest` on JDK 17 / Gradle 9.3.1 against an isolated export of exact code SHA `e745a3583bbfcbbaa059f60d6f5f28c4de0f4760`, with Android API 36.1, inert Firebase configuration, and a temporary debug signer. **BUILD SUCCESSFUL; 39 tests, 0 failures, 0 errors, 0 skipped.** The focused matcher suite passed 4/4. Its XML confirms the standalone benchmark counts and labels.

An earlier focused Gradle attempt in the assigned worktree stopped before compilation because that staged SDK lacked accepted licenses for API 36.1 and Platform-Tools. The successful isolated full build resolves that environment blocker for code verification; it does not verify a physical device. Benchmark limits: only 30 fictional, fixed-string cases against 16 fixed candidates; no OCR, ASR, image variation, catalog-scale or real merchant data; a simple char-ngram matcher without transliteration normalization. Both new atta pack-size cases abstained (`hold-029` ambiguous margin, `hold-030` score below threshold), while the baseline wrongly accepted `hold-012` as chai. Keep these misses visible during later alias comparison.

Assigned files: `SupplierSkuMatcher.kt`, `SupplierSkuAliases.kt`, `SupplierSkuHoldout.kt`, `SupplierSkuMatcherTest.kt`, and this summary. No app flow, provider call, external account, publication, or physical-device action was performed. No blockers remain for starting Phase 09 plan 09-02 from this matcher entry point. **Next owner:** Sol for integration review; then the assigned Terra lane for 09-02/09-03 sequencing.
