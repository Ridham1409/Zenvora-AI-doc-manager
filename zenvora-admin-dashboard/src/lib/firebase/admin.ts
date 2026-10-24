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

/**
 * Initializes and returns the Firebase Admin SDK singleton.
 * Safely handles missing credentials without crashing server boot.
 */
export function getFirebaseAdmin(): AdminInitResult {
  if (cachedInitResult) {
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

    const projectId = process.env.FIREBASE_PROJECT_ID || process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID || "zenvora-ai-document-manager";
    let clientEmail = process.env.FIREBASE_CLIENT_EMAIL;
    let privateKey = process.env.FIREBASE_PRIVATE_KEY;

    // Check if full JSON service account was provided in an env variable
    const serviceAccountJson = process.env.FIREBASE_SERVICE_ACCOUNT_KEY || process.env.GOOGLE_APPLICATION_CREDENTIALS_JSON;
    if (serviceAccountJson) {
      try {
        const parsed = JSON.parse(serviceAccountJson);
        if (parsed.client_email && parsed.private_key) {
          clientEmail = parsed.client_email;
          privateKey = parsed.private_key;
        }
      } catch (_e) {
        // Not valid JSON, ignore
      }
    }

    if (privateKey) {
      // Strip surrounding quotes if present (common when copy-pasting into Vercel)
      privateKey = privateKey.trim();
      if ((privateKey.startsWith('"') && privateKey.endsWith('"')) || 
          (privateKey.startsWith("'") && privateKey.endsWith("'"))) {
        privateKey = privateKey.substring(1, privateKey.length - 1);
      }
      // Normalize escaped newlines in environment variable
      privateKey = privateKey.replace(/\\n/g, "\n").trim();
    }

    if (clientEmail) {
      clientEmail = clientEmail.trim();
      if ((clientEmail.startsWith('"') && clientEmail.endsWith('"')) || 
          (clientEmail.startsWith("'") && clientEmail.endsWith("'"))) {
        clientEmail = clientEmail.substring(1, clientEmail.length - 1);
      }
    }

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

    // In local dev without credentials, initialize with project ID (mock or limited mode)
    // Note: token verification will require valid service account credentials
    cachedInitResult = {
      app: null,
      auth: null,
      firestore: null,
      isConfigured: false,
      statusMessage:
        "Firebase Admin credentials not configured. Please set FIREBASE_CLIENT_EMAIL and FIREBASE_PRIVATE_KEY in .env.local or Vercel.",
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
