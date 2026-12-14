# AI Digital CEO — Production Backend Server

Deployable TypeScript/Express backend for **AI Digital CEO** keeping `GEMINI_API_KEY`, Gumroad, payment webhook secrets, Cloud Storage, and Cloud Scheduler credentials strictly server-side.

## Modules Included
- `src/config.ts` — Environment config loader, Firebase Admin named Firestore client (`ai-studio-android-aidigita-97402a6c-a9df-4523-8db0-9889b35a8840`), and honest missing-credentials detector.
- `src/authMiddleware.ts` — Firebase ID Token verification (`Bearer`), constant-time `X-Scheduler-Secret` verification, and HMAC-SHA256 webhook signature verification.
- `src/modules/geminiServer.ts` — Server-side Gemini API calls (`GEMINI_API_KEY` from `process.env` only).
- `src/modules/gumroadCommerce.ts` — Live Gumroad API v2 connection test (`GET /v2/user`) + QA & CEO Approval gated publishing.
- `src/modules/storageAndDelivery.ts` — Live Firebase Storage bucket verification + 24-hour signed download URL dispatch for verified paid real orders.
- `src/modules/schedulerJobs.ts` — Cloud Scheduler daily job runner (`POST /api/v1/scheduler/daily-run`) enforcing approval gates and zero autonomous spend.

## Quick Deploy (Google Cloud Run)
1. Copy `.env.example` to `.env` (or configure secrets in Google Secret Manager — never commit `.env`).
2. Build and deploy:
   ```bash
   cd backend
   npm install
   npm run build
   gcloud run deploy ai-digital-ceo-backend --source . --region asia-south1
   ```
3. Paste your deployed HTTPS Cloud Run URL into **Settings -> Backend Server URL** inside the Android app and tap **Test Live Connection** (`लाइव कनेक्शन टेस्ट करें`).
4. Create a Google Cloud Scheduler job targeting `POST https://<your-cloud-run-url>/api/v1/scheduler/daily-run` with header `X-Scheduler-Secret: <SCHEDULER_AUTH_SECRET>` and JSON body `{"userId":"<your-firebase-uid>","language":"HI"}`.
