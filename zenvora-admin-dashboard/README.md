# Zenvora Admin Console

> **Secure Administration & Telemetry Console for Zenvora — AI Document Manager**

The **Zenvora Admin Console** is a specialized, production-ready web application designed for engineering, product, and operations teams to monitor application stability, crash diagnostics, performance benchmarks, and ad monetization metrics.

---

## 🛡️ Critical Privacy & Security Architecture

### 1. Zero Document Data Ingestion
**Zenvora is local-first by design.** The admin dashboard is strictly isolated from user document content:
- **NO document content ingestion:** The dashboard never requests, accepts, indexes, stores, or renders user documents, PDFs, images, filenames, or OCR extracted text.
- **Strictly operational telemetry:** Only aggregated, non-PII operational events (such as session counts, crash stacks, and ad impressions) are processed.

### 2. Server-Side Authorization Gate
- **Client Security:** Firebase Web SDK handles client authentication. Service account private keys and OAuth secrets are **NEVER** exposed to client bundles.
- **Server Verification:** All protected API routes (`/api/*`) verify cryptographic Bearer ID tokens via the Firebase Admin SDK.
- **Administrator Allowlist:** Access is restricted to emails configured in the `ADMIN_EMAILS` environment variable (or accounts with verified `{ admin: true }` custom claims). Unauthenticated requests receive `401 Unauthorized`; non-allowlisted accounts receive `403 Forbidden`.

---

## 📊 Modules

| Module | Route | Functionality |
| :--- | :--- | :--- |
| **Overview** | `/` | Operational health of all 5 subsystems, SLA target benchmarks, quick navigation. |
| **Google Analytics** | `/analytics` | Audience metrics, session trends, active devices, and top feature events. Explicit connection states. |
| **Firebase Crashlytics** | `/crashlytics` | Crash-free user rates, ANR diagnostics, verified deep links to Firebase Console, BigQuery export guide. |
| **Performance** | `/performance` | Cold app launch latency (`_app_start`), frozen frames, screen rendering traces. |
| **AdMob Reports** | `/admob` | Official publisher revenue, clear separation of **Estimated vs Finalized** revenue, impressions, CTR, eCPM. |
| **Security & Settings** | `/security` | Live allowlist viewer, active session details, masked server environment variable audit. |

---

## 🚀 Quick Start

### 1. Install Dependencies
```bash
cd zenvora-admin-dashboard
npm install
```

### 2. Configure Environment Variables
Copy the template and supply your credentials:
```bash
cp .env.example .env.local
```

| Key | Context | Description |
| :--- | :--- | :--- |
| `NEXT_PUBLIC_FIREBASE_API_KEY` | Client (Public) | Firebase Web API Key |
| `NEXT_PUBLIC_FIREBASE_PROJECT_ID` | Client (Public) | Target Firebase Project (`zenvora-ai-document-manager`) |
| `ADMIN_EMAILS` | Server (Private) | Comma-separated allowlist of authorized administrator emails |
| `FIREBASE_CLIENT_EMAIL` | Server (Private) | Google Cloud Service Account Client Email |
| `FIREBASE_PRIVATE_KEY` | Server (Private) | Google Cloud Service Account Private Key |
| `GA4_PROPERTY_ID` | Server (Private) | Numeric Google Analytics 4 Property ID |
| `ADMOB_PUBLISHER_ID` | Server (Private) | AdMob Publisher ID (`pub-xxxxxxxxxxxxxxxx`) |

### 3. Run Development Server
```bash
npm run dev
```
Open [http://localhost:3001](http://localhost:3001) in your browser.

### 4. Run Unit Tests
```bash
npm test
```

### 5. Production Build
```bash
npm run build
npm start
```
