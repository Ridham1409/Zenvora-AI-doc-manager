import "server-only";
import * as admin from "firebase-admin";

interface AdminInitResult {
  app: admin.app.App | null;
  auth: admin.auth.Auth | null;
  firestore: admin.firestore.Firestore | null;
  isConfigured: boolean;
  statusMessage: string;
}

let cachedInitResult: AdminInitResult | null = null;

function sanitizePrivateKey(raw?: string): string | undefined {
  if (!raw) return undefined;
  let key = raw.trim();

  // If user pasted entire service account JSON into FIREBASE_PRIVATE_KEY
  if (key.startsWith("{")) {
    try {
      const parsed = JSON.parse(key);
      if (parsed.private_key) return sanitizePrivateKey(parsed.private_key);
    } catch (_) {}
  }

  // Strip leading/trailing quotes (single, double, or backticks)
  key = key.replace(/^["'`]+|["'`]+$/g, "").trim();

  // If base64 encoded
  if (!key.includes("-----BEGIN PRIVATE KEY-----")) {
    try {
      const decoded = Buffer.from(key, "base64").toString("utf8");
      if (decoded.includes("-----BEGIN PRIVATE KEY-----")) {
        key = decoded.trim();
      }
    } catch (_) {}
  }

  // Replace escaped newlines (handles \n, \\n, \\\n, etc.) and carriage returns
  key = key.replace(/\\+n/g, "\n").replace(/\\+r/g, "").replace(/\r/g, "").trim();

  // Check if header/footer are intact; if missing, restore standard PKCS#8 PEM wrapper
  if (!key.includes("-----BEGIN PRIVATE KEY-----")) {
    key = `-----BEGIN PRIVATE KEY-----\n${key}\n-----END PRIVATE KEY-----\n`;
  }

  return key;
}

/**
 * Initializes and returns the Firebase Admin SDK singleton.
 * Safely handles missing credentials without crashing server boot.
 */
export function getFirebaseAdmin(): AdminInitResult {
  if (cachedInitResult && cachedInitResult.isConfigured) {
    return cachedInitResult;
  }

  try {
    if (admin.apps.length > 0) {
      const app = admin.app();
      cachedInitResult = {
        app,
        auth: admin.auth(app),
        firestore: admin.firestore(app),
        isConfigured: true,
        statusMessage: "Firebase Admin SDK initialized successfully.",
      };
      return cachedInitResult;
    }

    let projectId = process.env.FIREBASE_PROJECT_ID || process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID || "zenvora-ai-document-manager";
    let clientEmail = process.env.FIREBASE_CLIENT_EMAIL;
    let rawPrivateKey = process.env.FIREBASE_PRIVATE_KEY;

    // Check if full JSON service account was provided in an env variable
    const serviceAccountJson = process.env.FIREBASE_SERVICE_ACCOUNT_KEY || process.env.GOOGLE_APPLICATION_CREDENTIALS_JSON || process.env.FIREBASE_SERVICE_ACCOUNT;
    if (serviceAccountJson) {
      try {
        const parsed = JSON.parse(serviceAccountJson);
        if (parsed.client_email && parsed.private_key) {
          clientEmail = parsed.client_email;
          rawPrivateKey = parsed.private_key;
          if (parsed.project_id) projectId = parsed.project_id;
        }
      } catch (_e) {
        // Not valid JSON, ignore
      }
    }

    // If entire JSON was pasted into FIREBASE_PRIVATE_KEY
    if (rawPrivateKey && rawPrivateKey.trim().startsWith("{")) {
      try {
        const parsed = JSON.parse(rawPrivateKey.trim());
        if (parsed.client_email) clientEmail = parsed.client_email;
        if (parsed.private_key) rawPrivateKey = parsed.private_key;
        if (parsed.project_id) projectId = parsed.project_id;
      } catch (_e) {}
    }

    if (clientEmail) {
      clientEmail = clientEmail.trim().replace(/^["'`]+|["'`]+$/g, "");
    }

    const privateKey = sanitizePrivateKey(rawPrivateKey);

    if (clientEmail && privateKey) {
      const app = admin.initializeApp({
        credential: admin.credential.cert({
          projectId,
          clientEmail,
          privateKey,
        }),
        projectId,
      });

      cachedInitResult = {
        app,
        auth: admin.auth(app),
        firestore: admin.firestore(app),
        isConfigured: true,
        statusMessage: "Firebase Admin SDK initialized with service account.",
      };
      return cachedInitResult;
    }

    // Attempt Application Default Credentials (e.g., Cloud Run, GCF, or GOOGLE_APPLICATION_CREDENTIALS)
    if (process.env.GOOGLE_APPLICATION_CREDENTIALS) {
      const app = admin.initializeApp({
        credential: admin.credential.applicationDefault(),
        projectId,
      });

      cachedInitResult = {
        app,
        auth: admin.auth(app),
        firestore: admin.firestore(app),
        isConfigured: true,
        statusMessage: "Firebase Admin SDK initialized with Application Default Credentials.",
      };
      return cachedInitResult;
    }

    cachedInitResult = {
      app: null,
      auth: null,
      firestore: null,
      isConfigured: false,
      statusMessage:
        "Firebase Admin credentials not configured. Please set FIREBASE_CLIENT_EMAIL and FIREBASE_PRIVATE_KEY in Vercel Environment Variables.",
    };
    return cachedInitResult;
  } catch (err: unknown) {
    const errorMsg = err instanceof Error ? err.message : String(err);
    console.error("[Firebase Admin] Initialization error:", errorMsg);
    cachedInitResult = {
      app: null,
      auth: null,
      firestore: null,
      isConfigured: false,
      statusMessage: `Failed to initialize Firebase Admin SDK: ${errorMsg}`,
    };
    return cachedInitResult;
  }
}
