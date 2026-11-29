# VyaparFlow

VyaparFlow gives merchants an Android voice capture tool and a laptop dashboard for the same shop. The first release target is to confirm a spoken product on Android and see it appear automatically on the Next.js dashboard.

| Area | Directory | Baseline |
| --- | --- | --- |
| Android | [android/](android/README.md) | Existing Kotlin and Compose source. Build recovery and Firebase smoke test are next. |
| Web | [frontend/](frontend/README.md) | Reserved for the Next.js application and the reviewed Google AI Studio export. |
| API | [backend/](backend/README.md) | Reserved for FastAPI, profile operations, and server-side speech integration. |

Start at the [feature catalog](FEATURES.md), [team handoff](.planning/TEAM-HANDOFF.md), and [roadmap](.planning/ROADMAP.md). Agents start with [AGENTS.md](AGENTS.md). Claude Code and Gemini CLI load it through [CLAUDE.md](CLAUDE.md) and [GEMINI.md](GEMINI.md).

## Run the hackathon prototype

Install Docker with Compose v2 or newer. From the repository root:

```sh
docker compose up --build
```

Open [http://localhost:3000](http://localhost:3000). At [Try the demo](http://localhost:3000/#demo), choose a sample command, review the draft, then confirm it to see the fictional shop update. No `.env`, account, microphone, or API key is required. The first build needs internet access to download the base image, npm packages, and fonts.

Docker serves the interactive web prototype only. Google sign-in, live Firestore sync, the FastAPI service, and the mobile apps are not part of this key-free run. The demo does not write to a real shop.

If port 3000 is busy, run `VYAPARFLOW_PORT=3001 docker compose up --build` and open `http://localhost:3001`. Stop the prototype with `docker compose down`.

## Android baseline

Open `android/` in Android Studio. The initial Android import comes from source revision `9f6427000623416e28a7f3866635d4e75e67ea22`. Team members can use [the Android setup notes](android/README.md) with the approved Firebase project. The imported project requires the missing Gradle wrapper files and a working Firebase/signing setup before the team can produce and test the CI APK.

The original Android checkout retains its own Git history, local tooling, and launch assets. This monorepo starts with a separate history containing the reviewed source and shared planning documents. See [Android context](CONTEXT.md) and [historical Android status](STATUS.md) for the original prototype inventory.
