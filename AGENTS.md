# VyaparFlow collaborator instructions

## Start each session

1. Check the current branch and working tree. Read the [team handoff](.planning/TEAM-HANDOFF.md) for the active assignment, owner, and blockers.
2. Read the [feature catalog](FEATURES.md) for feature scope and status, then the relevant [roadmap](.planning/ROADMAP.md) and [requirements](.planning/REQUIREMENTS.md) sections for acceptance checks. The [project context](.planning/PROJECT.md) records product and architecture decisions. Use [planning state](.planning/STATE.md) to identify the current phase.
3. Confirm the assigned owner and file scope before editing. In a long-running session, re-read the affected contract and handoff before integration.

## Phase 09 handoff

- Resume from `docs/phase-09-handoff` and read [Phase 09 context](.planning/phases/09-kotlin-supplier-restock/09-CONTEXT.md), [current state](.planning/STATE.md) and the [team handoff](.planning/TEAM-HANDOFF.md). The first four plans are integrated. 09-05 has a documented Adaption blocker and retains the baseline. [09-06 fixture verification](.planning/phases/09-kotlin-supplier-restock/09-06-PLAN.md) is the next assignment when Varad asks to begin.
- Claude leads the next orchestration session. Keep one active orchestrator and disjoint worker file scopes. On a return to Codex, use `gpt-6.2-sol` to orchestrate, `gpt-6.1-terra` for implementation and `gpt-6-luna` for bounded work and evidence. In each environment, name the actual model and record the exact base SHA. If an assigned model is unavailable, report it before substituting.
- Work in the existing Kotlin Android app and FastAPI service. Use the confirmed stock-only path, the fixture-scoped Gnani relay and server-side credentials. Keep the dashboard as an observer and preserve the Firestore rules and Deepgram contracts. Adaption requires a genuine screened export. Prune remains stretch after Gnani works.
- Plan 09-06 covers product verification. Preview deployment, provider/account actions, APK release and submission need their corresponding approval. Webwiz eligibility, both Cyberwave steps and the signed-in Devfolio cutoff remain separate release gates.

## Ownership

- Shreyesh, also called Shresh, owns the Next.js frontend in `frontend/`. An agent working on his behalf should use the frontend assignment in the handoff.
- Android is developed and built directly in the monorepo (`android/`); Google AI Studio is no longer part of the workflow. Varad owns build verification, shared Firebase configuration, and physical-device QA.
- Tanmay's assignment is pending. The handoff proposes device and release QA.
- Use one shared Firebase project and named Firestore database. Use fictional fixtures for demos and tests. Never put provider credentials, signing material, private cloud configuration, or real merchant data in the repository.
- Update the current assignment or status in the handoff in the same pull request when a deliverable, contract, or blocker changes. Record the test evidence and next owner.

## Android verification

- Use GitHub Actions through `gh` for build and test verification. The Android job runs `./gradlew :app:assembleDebug :app:testDebugUnitTest` on JDK 17. Record the run link and exact tested SHA, then verify changed device behavior on a physical test phone before calling it verified.

## Parallel work and handoffs

- Commit each completed numbered plan with a single author and omit co-author trailers. Preserve the verified source SHA when recording documentation-only handoff commits.
- Keep shared context in Git. Work on the assigned feature branch or worktree, record the base revision when handing work off, and preserve other people's uncommitted changes. Coordinate ownership before two sessions edit the same files.
- At the start of a new assignment and before merging, fetch the shared remote when available and check for changes to the feature scope and contract. Integrate shared changes using the team's normal review workflow. Other sessions see a handoff after the branch or PR is shared and they fetch or open that revision.
- Record durable working rules in this file. Put feature status and evidence in FEATURES.md, team assignments and blockers in the handoff, and scope or contract changes in the relevant planning file. Keep CLAUDE.md and GEMINI.md as entry points to this file.
- When handing off work, include the branch or commit, what changed, the checks and results, unresolved blockers, and the next action and owner. Keep raw chat, secrets, merchant data, and personal environment details out of shared notes.

## Browser policy

Use Obscura for headless browser automation, scraping, and localhost inspection. Prefer the configured Obscura MCP server. On Varad's machine the executable is `/home/varad/.local/bin/obscura`. Use Obscura's CDP endpoint if required. Never launch headless Chrome or Chromium, including through Playwright or Puppeteer.
