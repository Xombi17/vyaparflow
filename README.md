# VyaparFlow

VyaparFlow gives merchants an Android voice capture tool and a laptop dashboard for the same shop. The first release target is to confirm a spoken product on Android and see it appear automatically on the Next.js dashboard.

| Area | Directory | Baseline |
| --- | --- | --- |
| Android | [android/](android/README.md) | Kotlin and Compose app. This integration branch uses the private Android Git repository. |
| Web | [frontend/](frontend/README.md) | Reserved for the Next.js application and the reviewed Google AI Studio export. |
| API | [backend/](backend/README.md) | Reserved for FastAPI, profile operations, and server-side speech integration. |

Start at the [feature catalog](FEATURES.md), [team handoff](.planning/TEAM-HANDOFF.md), and [roadmap](.planning/ROADMAP.md). Agents start with [AGENTS.md](AGENTS.md). Claude Code and Gemini CLI load it through [CLAUDE.md](CLAUDE.md) and [GEMINI.md](GEMINI.md).

## Android checkout

This integration branch uses the private [Android repository](https://github.com/Xombi17/vyapar-flow-android) as the `android/` submodule. Team members need access to that repository. The public submission branch contains a self-contained source snapshot.

Initialize the submodule in a fresh checkout, then select its tracking branch:

```sh
git submodule update --init --checkout android
git -C android switch main
```

From then on, update Android directly:

```sh
cd android
git pull --ff-only
```

Commit Android changes in the Android repository. After an Android commit is available there, record the new submodule revision in the monorepo with `git add android` and a separate commit. The monorepo records one specific Android revision for repeatable checkouts.

Open `android/` in Android Studio and follow the [Android setup notes](android/README.md). Build recovery and the Firebase sign-in smoke test are still pending. See [Android context](CONTEXT.md) and [historical Android status](STATUS.md) for the prototype inventory.
