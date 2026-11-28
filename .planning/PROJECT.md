# VyaparFlow

**Draft for review · 28 November 2026 IST**

VyaparFlow helps an artisan or small retailer turn a spoken description into a digital catalog entry while serving customers. The website explains the product, creates the merchant account and provides the workspace for reviewing and managing the business. The Android app is the tool for capturing work in the shop. A merchant uses the same account on both.

## Recommended submission

On the public homepage, open a sample dashboard or sign in with Google and create a shop. Sign into the Android app with the same Google account, speak a Hinglish item description, correct one field, and confirm. Leave the laptop dashboard open and show the newly saved product as it appears automatically. Then change the shop name on the web and show it update on Android. Use a fictional handloom shop. Compare one timed voice task to the equivalent manual form as a rehearsal measure. If the core passes, add a shareable catalog card or one spoken low-stock query.

Suggested pitch: “A merchant speaks a product into their phone. The owner can review the saved listing on the web before sharing it.”

## Architecture decision for review

| Approach | Trade-off |
| --- | --- |
| Keep Android disconnected and put FastAPI behind the web | Preserves the demo app as-is. A merchant would have separate shop data and the phone-to-web story would be absent. |
| Share Firebase Auth and Firestore now, add FastAPI alongside Android's existing data source | Recommended. Android keeps its connected catalog write and local voice logic. Both clients subscribe to the same merchant records in the named Firestore database. FastAPI owns web onboarding and server-side services. This proves the shared workflow with limited Android changes. |
| Route both clients through FastAPI immediately | Centralizes validation and audit early. Requires broad Android repository and offline changes during the submission window. Adopt one mutation at a time for the final-year build. |

Use one Firebase project and challenge-only data. The laptop runs the Next.js dashboard in a browser. Android is the quick capture tool and the dashboard is the place to review the same shop. Both subscribe to the shared profile and catalog. FastAPI handles web profile writes and authenticated services such as streaming speech. Verify Firebase ID tokens through Firebase Admin, use the verified UID to scope every request, and keep Android on the existing named database during the demo. Deploy the Next.js website and FastAPI over HTTPS. Cloud Run with a dedicated runtime identity and Application Default Credentials is the proposed API host if the team has access. Keep guest mode separate and label demo data. A web demo can use synthetic read-only data.

## Repository decision for review

Proposed submission layout:

```text
vyaparflow/
  .git/
  .github/workflows/
  .planning/
  README.md
  android/
  frontend/
  backend/
```

Keep the current Android repository with its original Git history, any local edits, ignored files and launch media as a private archive. If the literal original-directory layout is important, move those original contents including the original Git directory into `android/` after approval and make the public submission from an allowlisted copy in a separate staging checkout. A normal public monorepo has one root Git repository and normal tracked directories. A nested `.git` or submodule requires a separate checkout and undermines a one-clone submission. If three independently published repositories are required, use a separate aggregator and budget the extra CI and checkout work.

Prefer a fresh public history from the reviewed allowlist. Audit the staged tree and the history intended for publication. If reusing public history, scan every reachable ref being published. Exclude project-specific client config, environment files, signing keys, merchant data, local MCP settings and raw media unless reviewed and explicitly needed. Rotate any real secret found in material previously exposed. Review sample content, fonts, images and video rights before publication. Tag the verified submission revision and include reproducible setup instructions.

## Product expansion

| Audience | Operation | Where voice helps |
| --- | --- | --- |
| Home sellers and artisan collectives | Photo and voice capture, variant counts, bilingual cards, cooperative review | Describe items while working and hand off listing review to a coordinator. |
| Kiranas and counter staff | Sales, udhaar, restock and wastage | Capture changes during a shift with a spoken readback and correction. |
| Small wholesalers | Cases versus units, supplier bills, purchase orders, collections | Dictate bulk quantities and reconcile inventory later on the web. |
| Repair shops and service microbusinesses | Estimate, parts used, job completion and receipt | Record work while handling tools. |
| Owners and bookkeepers | Approvals, CSV export, reconciliation and exception review | Review staff or merchant entries at a desk with scoped access. |

After the challenge, prioritize shared audit history and safe voice corrections, then durable offline stock changes, cashier and owner roles, and accountant export. Build partner integrations only when test access and clear operational requirements are available.

[Firebase ID token verification](https://firebase.google.com/docs/auth/admin/verify-id-tokens) · [Firestore rules and server access](https://firebase.google.com/docs/firestore/security/get-started) · [Cloud Run service identity](https://docs.cloud.google.com/run/docs/securing/service-identity)
