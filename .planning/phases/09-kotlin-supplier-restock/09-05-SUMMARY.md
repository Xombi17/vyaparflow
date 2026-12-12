# Phase 09 plan 09-05 · Adaption evidence status

Lane base `bcbf25189658862456bea1e3b21cb62919301db2` on `codex/phase-09-05-adaption-evidence`. Initial evidence commit `c5154816bf11e125877ee2605195d18b888ce21c`.

## Outcome: blocked fallback, baseline retained

No Adaption comparison or sponsor claim is available. At this assignment, no authorized Adaption account entitlement or genuine export/run was available, and no Adaption connector was found. The lane performed no live service/account use, consent action, upload, or provider call. It did not fabricate or seed a mock export. No tests or build were run for this fallback.

The existing baseline alias source remains unchanged and empty. No export-derived aliases were screened, accepted, or measured. Do not interpret this summary as evidence of Adaption use or improvement.

## Previously measured baseline reference

These are the recorded Phase 09 plan 09-01 results, not a rerun in this lane:

- Matcher source SHA measured: `e745a3583bbfcbbaa059f60d6f5f28c4de0f4760`.
- Frozen holdout v1.1, dated `2026-12-12`: 30 fictional cases, canonical SHA-256 `63a0d2920d323d0ae0eea3dc3225d2646df765ec52b8fb94d67a83d40f629d37`.
- Baseline aliases: empty (`SupplierSkuAliases.baseline`). No Adaption export was used.
- SKU top-1: 10/29 labeled cases. Abstentions: 19/30 (1 expected, 18 unexpected). Decision accuracy including the expected abstention: 11/30.
- Hard subgroup: 9/24 labeled cases top-1; 14/24 unexpected abstentions, plus one expected abstention among 25 hard rows.
- Recorded failure: `hold-012` (“गुड़ 500 gram”) was incorrectly accepted as `sku_chai_500g`. Atta pack contrast cases `hold-029` and `hold-030` both abstained.

See [09-01-SUMMARY.md](09-01-SUMMARY.md) for the recorded freeze commits, Kotlin/JUnit and Android build evidence, fixed candidate set, normalization, thresholds, and limitations. Those checks are historical evidence and were not repeated for this 09-05 fallback.

## Gates and evidence required to resume

Varad can authorize the event account and generation of a genuine export from the fictional train-only rows. Evaluation can begin once that export is available for screening. Before claiming a comparison, retain the following evidence.

1. The genuine export identifier and run identifier/date, plus the authorized account/entitlement confirmation. Record screened, accepted, and rejected row counts without exposing credentials or account data.
2. Fictional train-only rows with disjoint IDs, each explicitly qualified by SKU and pack size. Screen generated aliases for SKU identity and pack semantics; record each reviewed disposition. Do not add fabricated export rows.
3. A confirmation that the frozen holdout was never uploaded, shown to the provider, used as training input, or used for tuning. Keep its source file and labels private to the benchmark.
4. A controlled paired run using the same production Kotlin matcher, candidate set, normalization, score and margin thresholds, and frozen holdout in both arms. The baseline arm must use the current empty alias source; the second arm may use only screened genuine export-derived aliases.
5. Both arms’ top-1 numerator/denominator over labeled cases, total / expected / unexpected abstentions, overall decision accuracy, hard subgroup metrics, per-case regressions, and reproducible test command. Keep the baseline if the export does not improve results or introduces unacceptable regressions.

Until those gates are met, the next owner is Varad to confirm authorized access and provide an authentic export path; Sol then reviews the access/evidence gate before Luna evaluates it. No source, fixture, account, or provider state was changed by this fallback lane.
