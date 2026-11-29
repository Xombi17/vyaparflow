# VyaparFlow

**A voice-first shop assistant for kiranas and small retailers.** Record stock changes and customer credit at the counter, then review the shop on a laptop.

[Run the Docker demo](#run-the-hackathon-prototype) · [Try the hosted demo](https://vyaparflow-frontend.vercel.app/#demo)

## Why VyaparFlow?

Typing stock changes and customer credit into a form interrupts checkout. Writing them down for later means entering the same information twice. VyaparFlow lets merchants record what happened while serving customers, without saving a misheard command automatically.

## How it works

1. **Speak at the counter.** On Android, say a command such as “Add 20 kg of sugar at ₹45 per kg.” The app supports Hindi, Hinglish, and English voice commands.
2. **Review before saving.** Check the detected item, quantity, and price. Correct any field, then confirm.
3. **Check the same shop on the web.** With the same Google account and a connection, the dashboard shows synced catalog updates, low-stock items, and the khata (customer credit ledger).

The connected prototype uses Firebase Auth and Firestore for shared shop data. Android supports on-device speech on compatible devices after setup; typed entry remains available if speech is unavailable. FastAPI handles authenticated profile operations and optional Deepgram speech services.

## Run the hackathon prototype

Install [Docker with Compose v2](https://docs.docker.com/compose/install/) and start Docker. The first build needs internet access to download the base image, npm packages, and fonts.

```sh
git clone https://github.com/Xombi17/vyaparflow.git
cd vyaparflow
docker compose up --build
```

Open **[http://localhost:3000](http://localhost:3000)**. No `.env` file, API keys, account, or microphone required.

### Try a sample restock

1. Open [Try live demo](http://localhost:3000/#demo).
2. Select **Add 20 kg of sugar at ₹45 per kg**.
3. Review the draft and select **Confirm**. Sugar stock changes from **38 kg to 58 kg** in the sample inventory. Select **Reset demo** to start over.

The Docker build runs the interactive web demo with fictional data. It does not run Google sign-in, live Firestore sync, FastAPI, or the mobile apps. The sample commands never update a real shop.

### Troubleshooting

- **Port 3000 is busy:** run `VYAPARFLOW_PORT=3001 docker compose up --build` and open [http://localhost:3001](http://localhost:3001). See [`.env.example`](.env.example) for the optional port setting.
- **Safari shows an unstyled page or the demo buttons don't respond:** open the same URL in Firefox or Chrome. Safari can attempt to load local assets over HTTPS; the judging container serves HTTP only.
- **Need startup logs?** Run `docker compose logs web`. To stop and remove the container, run `docker compose down` from the repository root.

## Repository guide

| Directory | Purpose |
| --- | --- |
| [frontend/](frontend/README.md) | Next.js landing page, interactive demo, and signed-in shop dashboard |
| [android/](android/README.md) | Native Kotlin app for voice capture and shop operations |
| [backend/](backend/README.md) | FastAPI service for authenticated shop profiles and optional cloud speech |
| [mobile/](mobile/README.md) | Expo-based iOS beta |

For connected development, follow the setup notes for each component. Do not commit credentials or real merchant data. See [FEATURES.md](FEATURES.md) for feature status and the [team handoff](.planning/TEAM-HANDOFF.md) for current work.
