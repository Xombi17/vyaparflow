# VyaparFlow Restock

**From delivery slips to confirmed stock**

A kirana owner receiving a delivery may see “12 atta” on a handwritten slip. VyaparFlow Restock gives that owner one Android screen to keep the slip in view, select the exact catalog item, and check the quantity before changing stock.

| Try it | What it shows |
| --- | --- |
| [Interactive sample shop](https://vyaparflow-frontend.vercel.app/#demo) | Review and confirm an inventory change with fictional data. Open the sugar example to see stock stay at **38 kg** during review and move to **58 kg** after confirmation. |
| [HackOdisha 6.0 project](https://devfolio.co/projects/vyaparflow-supplier-restock-baa4) | Submission, Android screenshots, and track entries. |
| [Product walkthrough](https://youtu.be/JdL_2H-ureg) | A 2:59 walkthrough of VyaparFlow’s broader voice-to-inventory flow. |

## Built at HackOdisha 6.0

Goa be Chillin added supplier-slip restocking to the existing VyaparFlow Android app and web dashboard.

1. Photograph a supplier slip and enter one line alongside it.
2. Check the suggested SKU or choose an item from the catalog.
3. Review stock on hand, quantity received, and the resulting total. Confirm once to update stock for that item.

The review below uses a fictional delivery of 12 pairs. The app shows **4 + 12 = 16** before saving.

<img src="docs/images/supplier-restock-review.png" alt="Android restock review with an existing catalog item, quantity received of 12, and a confirmation preview of 4 plus 12 equals 16" width="336">

The Android workflow is in [SupplierBillScannerSheet.kt](android/app/src/main/java/com/example/ui/screens/SupplierBillScannerSheet.kt). The [inventory transaction](android/app/src/main/java/com/example/data/VyaparRepository.kt) checks the prior quantity before writing. The [matcher evaluation](.planning/phases/09-kotlin-supplier-restock/09-01-SUMMARY.md) uses 30 fictional supplier lines.

## Run the sample shop locally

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

## Architecture

| Component | Role |
| --- | --- |
| [Android](android/README.md) · Kotlin and Jetpack Compose | Counter-side voice capture, draft review, and shop operations. Supports on-device speech on compatible devices after setup. |
| [Web](frontend/README.md) · Next.js and TypeScript | Standalone browser demo and a signed-in dashboard for the connected shop. |
| [API](backend/README.md) · FastAPI | Authenticated shop profile operations and optional Deepgram speech services. Not needed for the Docker demo. |
| Firebase Auth and Cloud Firestore | Shared Google sign-in and shop data for connected mobile and web clients. |
| [iOS beta](mobile/README.md) · Expo | Companion prototype; separate from the Docker walkthrough. |

See the [feature catalog](FEATURES.md) for verified, prototype, and simulated features, or the [roadmap](.planning/ROADMAP.md) for planned work. Follow the component guides for connected development. Do not commit credentials or real merchant data.
