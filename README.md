# VyaparFlow

**Voice-first inventory and customer credit for neighborhood shops.**

VyaparFlow helps kirana owners and small retailers record stock changes and customer credit while serving customers. Speak a command on Android, review the draft, and confirm it. When connected, merchants can also manage their shop from the web dashboard.

## Try VyaparFlow

| Resource | Link | What to expect |
| --- | --- | --- |
| **Live web demo** | [Open the interactive demo](https://vyaparflow-frontend.vercel.app/#demo) | Try the fictional sample shop without an account. |
| **Web app** | [Open VyaparFlow](https://vyaparflow-frontend.vercel.app/) | Landing page and signed-in dashboard for connected shops. |
| **Android app** | [Download APK](https://github.com/Xombi17/vyaparflow/releases/download/v-latest/app-debug.apk) · [Release page](https://github.com/Xombi17/vyaparflow/releases/tag/v-latest) | Rolling **debug** build for Android; see [installation](#install-the-android-app). |
| **Source and releases** | [GitHub repository](https://github.com/Xombi17/vyaparflow) · [All releases](https://github.com/Xombi17/vyaparflow/releases) | Source code and available Android builds. |
| **Video demonstration** | [Watch on YouTube](https://youtu.be/3tfOctj_QQE) | Watch the VyaparFlow demonstration. |

![VyaparFlow sample shop showing a customer credit draft beside the inventory and low-stock indicators](docs/images/shop-demo.webp)

## Judges: run the demo with Docker

The Docker walkthrough runs the **standalone web demo with fictional data**. It does not require an account, microphone, `.env` file, Firebase configuration, or API keys. Google sign-in, live sync, cloud speech, and the mobile apps are not part of this Docker run.

### 1. Install prerequisites

- Install [Docker Desktop](https://www.docker.com/products/docker-desktop/) for Windows or macOS, or [Docker Engine and the Compose plugin](https://docs.docker.com/engine/install/) for Linux. Start Docker before continuing.
- Install [Git](https://git-scm.com/downloads) to clone the repository, or download the ZIP as described below.
- An internet connection is needed for the first image build.

Verify Docker and Compose are available:

```sh
docker --version
docker compose version
```

### 2. Download the project

Clone the repository:

```sh
git clone https://github.com/Xombi17/vyaparflow.git
cd vyaparflow
```

Alternatively, [download the source ZIP](https://github.com/Xombi17/vyaparflow/archive/refs/heads/main.zip), extract it, and open a terminal in the extracted `vyaparflow-main` folder. The folder must contain `docker-compose.yml`.

### 3. Build and start

From the repository root, run:

```sh
docker compose up --build
```

The first build downloads dependencies and may take a few minutes. Leave this terminal running. When the web service is ready, open **[http://localhost:3000](http://localhost:3000)** and navigate to **Try live demo**, or go directly to **[http://localhost:3000/#demo](http://localhost:3000/#demo)**.

### 4. Test the workflow

1. Select **Add 20 kg of sugar at ₹45 per kg** in the demo.
2. Review the draft. Sugar stock remains **38 kg** before confirmation.
3. Select **Confirm**. Sugar stock rises to **58 kg**.
4. Select **Reset demo** to restore the fictional sample inventory.

This demonstrates the review-before-save workflow. The browser demo uses examples and does not test Android microphone capture or cross-device sync.

### 5. Stop and troubleshoot

Press `Ctrl+C` in the running terminal, then run:

```sh
docker compose down
```

- **Docker cannot connect:** Start Docker Desktop or the Docker daemon, then retry.
- **Port 3000 is in use:** Set another port and start the service:

  ```sh
  VYAPARFLOW_PORT=3001 docker compose up --build
  ```

  Open [http://localhost:3001](http://localhost:3001). In PowerShell, use `$env:VYAPARFLOW_PORT=3001` before running `docker compose up --build`.
- **Need logs:** Run `docker compose logs web` from the project folder.
- **Safari shows an unstyled page or unresponsive buttons:** Try Firefox or Chrome. Safari may upgrade local asset requests to HTTPS, while the container serves HTTP only.
- **Cannot use Docker:** Try the [hosted demo](https://vyaparflow-frontend.vercel.app/#demo) instead.

## Install the Android app

1. On an Android device, open the [continuous build release](https://github.com/Xombi17/vyaparflow/releases/tag/v-latest).
2. Under **Assets**, download **`app-debug.apk`** and open it. Android may ask you to allow installs from your browser or file manager; enable that permission only if you trust the source.
3. Follow the install prompts. The connected app may require Google sign-in and network access; on-device speech requires compatible hardware and setup.

This is a **debug, pre-release build**, not a production-hardened app. Use fictional test data; do not use real merchant or financial data. See the [Android guide](android/README.md) for build and setup details.

## The merchant workflow

| Step | What the merchant does |
| --- | --- |
| **Capture** | Speak an inventory command in Hindi, Hinglish, or English on Android. Typed entry is available when speech isn't practical. |
| **Review** | Check the item, quantity, and price. Correct anything the app misheard before saving. |
| **Manage** | Open the same connected shop on a laptop to review the catalog, low-stock items, and khata (customer credit ledger). |

## Architecture

| Component | Role |
| --- | --- |
| [Android](android/README.md) · Kotlin and Jetpack Compose | Counter-side voice capture, draft review, and shop operations. Supports on-device speech on compatible devices after setup. |
| [Web](frontend/README.md) · Next.js and TypeScript | Standalone browser demo and a signed-in dashboard for the connected shop. |
| [API](backend/README.md) · FastAPI | Authenticated shop profile operations and optional Deepgram speech services. Not needed for the Docker demo. |
| Firebase Auth and Cloud Firestore | Shared Google sign-in and shop data for connected mobile and web clients. |
| [iOS beta](mobile/README.md) · Expo | Companion prototype; separate from the Docker walkthrough. |

See the [feature catalog](FEATURES.md) for verified, prototype, and simulated features, or the [roadmap](.planning/ROADMAP.md) for planned work. Follow the component guides for connected development. Do not commit credentials or real merchant data.
