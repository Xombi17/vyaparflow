# VyaparFlow collaborator instructions

## Start each session

1. Check the current branch and working tree. Read the [team handoff](.planning/TEAM-HANDOFF.md) for the active assignment, owner, and blockers.
2. Read the [feature catalog](FEATURES.md) for feature scope and status, then the relevant [roadmap](.planning/ROADMAP.md) and [requirements](.planning/REQUIREMENTS.md) sections for acceptance checks. The [project context](.planning/PROJECT.md) records product and architecture decisions. Use [planning state](.planning/STATE.md) to identify the current phase.
3. Confirm the assigned owner and file scope before editing. In a long-running session, re-read the affected contract and handoff before integration.

## Ownership

- Shreyesh, also called Shresh, owns the Next.js frontend in `frontend/`. An agent working on his behalf should use the frontend assignment in the handoff.
- Android is developed and built directly in the monorepo (`android/`); Google AI Studio is no longer part of the workflow. Varad owns local build verification, shared Firebase configuration, and physical-device QA.
- Tanmay's assignment is pending. The handoff proposes device and release QA.
- Use one shared Firebase project and named Firestore database. Use fictional fixtures for demos and tests. Never put provider credentials, signing material, private cloud configuration, or real merchant data in the repository.
- Update the current assignment or status in the handoff in the same pull request when a deliverable, contract, or blocker changes. Record the test evidence and next owner.

## Android verification

- From `android/`, run `./gradlew :app:assembleDebug :app:testDebugUnitTest` on JDK 17. Verify changed device behavior on a physical test phone before calling it verified.

## Parallel work and handoffs

- Keep shared context in Git. Work on the assigned feature branch or worktree, record the base revision when handing work off, and preserve other people's uncommitted changes. Coordinate ownership before two sessions edit the same files.
- At the start of a new assignment and before merging, fetch the shared remote when available and check for changes to the feature scope and contract. Integrate shared changes using the team's normal review workflow. Other sessions see a handoff after the branch or PR is shared and they fetch or open that revision.
- Record durable working rules in this file. Put feature status and evidence in FEATURES.md, team assignments and blockers in the handoff, and scope or contract changes in the relevant planning file. Keep CLAUDE.md and GEMINI.md as entry points to this file.
- When handing off work, include the branch or commit, what changed, the checks and results, unresolved blockers, and the next action and owner. Keep raw chat, secrets, merchant data, and personal environment details out of shared notes.

## Browser policy

Use Obscura for headless browser automation, scraping, and localhost inspection. Prefer the configured Obscura MCP server. On Varad's machine the executable is `/home/varad/.local/bin/obscura`. Use Obscura's CDP endpoint if required. Never launch headless Chrome or Chromium, including through Playwright or Puppeteer.
