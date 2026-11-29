# Phase 6 validation

Phase goal: freeze and submit one verified release candidate. The checks below distinguish file-presence checks from proof of actual release behavior. Record results, dates, source and candidate SHA in the phase evidence files; a missing or failed required result blocks completion.

| Requirement | Evidence and practical check | Gate |
| --- | --- | --- |
| SUB-01 | Compare eligibility, cutoff, rubric, Wispr instructions and all required fields against the current participant portal; record the source and time in 06-RELEASE-EVIDENCE.md. | Portal access and manual review; inaccessible or contradictory requirements block. |
| PRIV-01 | Review the fresh candidate clone, tracked tree, secret scan and APK contents; run existing simulator isolation and account isolation checks. Record methods and outcomes without exposing findings. | Human review and test results; exposed secrets or unverified isolation block. |
| DEMO-01 | Check exact SHA in clean clone, CI and deployment metadata; compare APK build provenance, version, signer and SHA-256 against the installed candidate. Run the physical phone-to-web flow, 4/6 stock checks, profile return path and reconnect without duplicate. | Physical device and deployed services required; missing provenance or a failed required path blocks. |
| DEMO-01 recording | Inspect the uncut recording for privacy and fidelity, portal format and candidate provenance; record location and checksum. Retain a separately identified, clearly labeled fallback recording and its checksum. | Human review; missing required recording or fallback blocks. |
| SUB-01 submission | Review the final manifest and judge access, submit the checked fields and links, and record the actual portal confirmation and time. | Final approval and any unavoidable portal authentication; missing receipt means not submitted. |

Automated commands in the plans check evidence-file presence and expected topics; they do not prove that a portal was inspected, a device test passed, an artifact corresponds to a commit, or a recording is accurate. The executor must inspect the underlying results and explicitly mark each item passed or blocked. If the release candidate changes, repeat affected checks and update the evidence before submission.
