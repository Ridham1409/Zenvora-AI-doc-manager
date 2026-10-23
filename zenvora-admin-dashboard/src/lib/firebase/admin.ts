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
    const clientEmail = process.env.FIREBASE_CLIENT_EMAIL;
    let privateKey = process.env.FIREBASE_PRIVATE_KEY;

    if (privateKey) {
      // Normalize escaped newlines in environment variable
      privateKey = privateKey.replace(/\\n/g, "\n");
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
        "Firebase Admin credentials not configured. Please set FIREBASE_CLIENT_EMAIL and FIREBASE_PRIVATE_KEY in .env.local.",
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
