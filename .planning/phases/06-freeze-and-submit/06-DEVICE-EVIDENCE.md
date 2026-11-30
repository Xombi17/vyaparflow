# Phase 6 physical rehearsal — blocked

30 November 2026 IST. Varad owns the APK and physical walk; Shreyesh owns the dashboard and visual checks. Candidate installed on the authorized CPH2573 (Android 17). The full walkthrough is pending. A partial Android voice check found a follow-up failure.

## Identity

- Match `.planning/phases/06-freeze-and-submit/06-RELEASE-EVIDENCE.md` ([release evidence](06-RELEASE-EVIDENCE.md)): SHA `f0c8ae966f492aaf4999c361dd43be77e1ba8891`, web deployment `dpl_HGXNLMPypg5Q9yXFzzvYXQGybEXu`, API deployment `dpl_2nVAyRhMMEe3q4hzDZjdk7iHQMLs`.
- CI APK `com.aistudio.vyaparflow.krmxvp`, `1.0.77` / `1081`, SHA-256 `c0a7abfcd8dfa616379bc408494b6ba456ae3e4c8f975e054893aa220b4b175d`, signer certificate SHA-256 `ab12877afbd0f411c649b603143c8654a856b073f21d4403d092aca3f8e97fe1`. Judge distribution is blocked by the App Check finding.
- Verified the existing build `1004` used the same signer, then ran the owner-approved `adb -d install -r`. Install succeeded without uninstall or data reset. Android reports `1.0.77` / `1081`; the pulled installed `base.apk` is byte-identical to the CI artifact.
- Before installation on an authorized team test phone, record only model, Android version, package version and signer. Preserve existing data; stop on signer mismatch, an existing newer build, or any required uninstall or reset. Do not use a personal merchant account or distribute the APK.

## Uncut fictional-data walkthrough

The numbered checks below remain unverified. Record observed results, including failures, not intended behavior.

**Observed on 1081 (Varad):** Android answered pending udhaar but did not understand the named QR request. **Local test build 1082:** physical speech still confused shop-wide and named balances and rejected the referential QR request. No payment was verified. [Local fix and retest checklist](06-ANDROID-VOICE-FOLLOWUP.md).

1. Sign in on phone and hosted dashboard with the same team-owned test account. Dictate one fictional item in Hinglish, correct the draft, verify inventory is unchanged before confirmation, then confirm once. Verify the same document and values appear on web without refresh.
2. Set its stock to 4, then 6. Verify low stock flags at 4 and clears at 6. Edit the fictional shop name on web; verify Android updates without refresh.
3. Disconnect, reconnect, confirm sync recovers without duplicate documents. Sign out; verify shop data clears. Using a second team-owned test account and only fictional records, verify account A data is not visible, including expected denial at authenticated API and Firestore boundaries.
4. Record cold Android startup in airplane mode separately. Check on-device speech and typed recovery; report each distinctly. Do not imply cloud sync without connectivity.
5. Check landing and dashboard layout at phone and desktop widths, keyboard operation, reduced-motion behavior, and release download destination. Public browser simulator is separate from signed-in sync. QR generation does not verify settlement; ONDC/credit previews are simulations.

## Recording and fallback

- **BLOCKED:** Confirm portal-required format, duration, content, judge access and Wispr Flow evidence. Record an uncut walk on the checked build and inspect it before sharing; exclude personal accounts, credentials, identifiers and merchant data.
- **BLOCKED:** No main or fallback recording observed. Keep a separately labeled fallback (for example, “Fictional browser simulator — no live sync”). Record the main/fallback locations, SHA-256 hashes, duration and intended access only after verification. Never describe fallback footage as live.
- Resume with observed results and recording locations, or the blocking failure. See [DEMO-01 and PRIV-01](../../REQUIREMENTS.md).
