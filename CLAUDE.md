# VyaparFlow project instructions for Claude Code

@AGENTS.md

Read the linked project documents in the shared startup checklist before editing. If this session skips imports, open [AGENTS.md](AGENTS.md) directly.

## Resume Phase 09 in Claude Code

Open a clean worktree or checkout of `docs/phase-09-handoff`. Fetch the private repository if needed. This branch carries the implemented wave 3 code, the numbered plans and the handoff evidence. Use a `codex/*` feature branch for further source changes so its push triggers the existing GitHub Actions workflow. Keep any working changes in a separate checkout from `main`.

Claude is the active orchestration lead for the next session. Read [current state](.planning/STATE.md), [team handoff](.planning/TEAM-HANDOFF.md), [Phase 09 context](.planning/phases/09-kotlin-supplier-restock/09-CONTEXT.md) and [09-06](.planning/phases/09-kotlin-supplier-restock/09-06-PLAN.md). Start 09-06 when Varad asks. Use the recorded [GitHub Actions run](https://github.com/Xombi17/vyaparflow/actions/runs/48958080152) for the existing source revision and keep physical-device and live-provider evidence pending until those checks actually run. Plan 09-05 has a documented Adaption fallback.

Before handing back to Codex, commit the completed plan and update the handoff with the branch, starting and result SHAs, checked source SHA and GitHub run link, device or provider evidence, blockers, and the next action and owner. One agent or tool owns edits to a file at a time. The Git checkpoint is sufficient to resume in either tool.
