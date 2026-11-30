# VyaparFlow

**Voice-first inventory and customer credit for neighborhood shops.**

VyaparFlow helps kirana owners and small retailers record stock changes and customer credit while serving customers. Speak a command on Android, review the draft, and confirm it. The same shop is available on a laptop when connected.

[Try the web demo](https://vyaparflow-frontend.vercel.app/#demo) · [Run with Docker](#run-the-hackathon-prototype) · [Architecture](#architecture)

![VyaparFlow sample shop showing a customer credit draft beside the inventory and low-stock indicators](docs/images/shop-demo.webp)

## Run the hackathon prototype

**Requires:** Docker with Compose v2 and internet access for the first build. No `.env` file, API keys, account, or microphone needed.

```sh
git clone https://github.com/Xombi17/vyaparflow.git
cd vyaparflow
docker compose up --build
```

Open **[localhost:3000](http://localhost:3000)**. In [Try live demo](http://localhost:3000/#demo), select **Add 20 kg of sugar at ₹45 per kg**. Review the draft, then select **Confirm**. The sample shop’s sugar stock stays at **38 kg** until confirmation, then rises to **58 kg**. **Reset demo** restores the sample inventory.

Docker runs the web demo with fictional data. Google sign-in, live sync, cloud speech, and mobile apps are not part of this run.

<details>
<summary>Troubleshooting and shutdown</summary>

- **Port 3000 is in use:** Run `VYAPARFLOW_PORT=3001 docker compose up --build`, then open [localhost:3001](http://localhost:3001). The optional port setting is documented in [`.env.example`](.env.example).
- **Safari shows an unstyled page or unresponsive buttons:** Open the URL in Firefox or Chrome. Safari may upgrade local asset requests to HTTPS, but the container serves HTTP only.
- **Logs:** Run `docker compose logs web`.
- **Stop:** Run `docker compose down` from the repository root.

</details>

## The merchant workflow

Entering stock changes or credit into a form takes attention away from the customer. Leaving it until closing time makes details easier to miss. VyaparFlow keeps the counter workflow short without treating a transcript as a confirmed transaction.

| Step | What the merchant does |
| --- | --- |
| **Capture** | Speak an inventory command in Hindi, Hinglish, or English on Android. Typed entry is available when speech isn't practical. |
| **Review** | Check the item, quantity, and price. Correct anything the app misheard before saving. |
| **Manage** | Open the same shop on a laptop to review the synced catalog, low-stock items, and the khata (customer credit ledger). |

## Architecture

| Component | Role |
| --- | --- |
| [Android](android/README.md) · Kotlin and Jetpack Compose | Counter-side voice capture, draft review, and shop operations. Supports on-device speech on compatible devices after setup. |
| [Web](frontend/README.md) · Next.js and TypeScript | Standalone browser demo and a signed-in dashboard for the connected shop. |
| [API](backend/README.md) · FastAPI | Authenticated shop profile operations and optional Deepgram speech services. Not needed for the Docker demo. |
| Firebase Auth and Cloud Firestore | Shared Google sign-in and shop data for connected mobile and web clients. |
| [iOS beta](mobile/README.md) · Expo | Companion prototype; separate from the Docker walkthrough. |

See the [feature catalog](FEATURES.md) for verified, prototype, and simulated features, or the [roadmap](.planning/ROADMAP.md) for planned work. Follow the component guides for connected development. Do not commit credentials or real merchant data.
