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

  // If user pasted entire service account JSON
  if (key.startsWith("{") || (key.includes('"private_key"') && key.includes('"client_email"'))) {
    try {
      const startIdx = key.indexOf("{");
      const endIdx = key.lastIndexOf("}");
      if (startIdx !== -1 && endIdx !== -1) {
        const jsonStr = key.slice(startIdx, endIdx + 1);
        const parsed = JSON.parse(jsonStr);
        if (parsed.private_key) return sanitizePrivateKey(parsed.private_key);
      }
    } catch (_) {}
  }

  // Strip leading/trailing quotes (single, double, backticks, escaped quotes)
  key = key.replace(/^[\s"'`\\]+|[\s"'`\\]+$/g, "").trim();

  // Handle base64 encoded entire key
  if (!key.includes("-----BEGIN") && !key.includes("PRIVATE KEY")) {
    try {
      const decoded = Buffer.from(key, "base64").toString("utf8");
      if (decoded.includes("PRIVATE KEY")) {
        key = decoded.trim();
      }
    } catch (_) {}
  }

  // Replace literal \n, \\n, etc. and carriage returns
  key = key.replace(/\\+n/g, "\n").replace(/\\+r/g, "").replace(/\r/g, "").trim();

  // Strip leading/trailing quotes again in case they were inside escaped newlines
  key = key.replace(/^[\s"'`\\]+|[\s"'`\\]+$/g, "").trim();

  // Extract the header and footer type (e.g. RSA PRIVATE KEY or PRIVATE KEY)
  const headerMatch = key.match(/-----BEGIN\s+([A-Z\s]+)-----/);
  const footerMatch = key.match(/-----END\s+([A-Z\s]+)-----/);
  const keyType = headerMatch ? headerMatch[1].trim() : (footerMatch ? footerMatch[1].trim() : "PRIVATE KEY");

  // Extract the base64 content by removing BEGIN, END, headers, and any non-base64 characters
  let body = key
    .replace(/-----BEGIN[\s\S]*?-----/g, "")
    .replace(/-----END[\s\S]*?-----/g, "")
    .replace(/[^A-Za-z0-9+/=]/g, ""); // Keep ONLY valid base64 chars

  if (!body) return undefined;

  // Format into standard 64-character PEM lines
  const chunks: string[] = [];
  for (let i = 0; i < body.length; i += 64) {
    chunks.push(body.slice(i, i + 64));
  }

  return "-----BEGIN " + keyType + "-----\n" + chunks.join("\n") + "\n-----END " + keyType + "-----\n";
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

    let projectId = process.env.FIREBASE_PROJECT_ID || process.env.FIREBASE_ADMIN_PROJECT_ID || process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID || "zenvora-ai-document-manager";
    let clientEmail = process.env.FIREBASE_CLIENT_EMAIL || process.env.FIREBASE_ADMIN_CLIENT_EMAIL || process.env.FIREBASE_SERVICE_ACCOUNT_EMAIL;
    let rawPrivateKey = process.env.FIREBASE_PRIVATE_KEY || process.env.FIREBASE_ADMIN_PRIVATE_KEY || process.env.FIREBASE_SERVICE_ACCOUNT_PRIVATE_KEY || process.env.GOOGLE_PRIVATE_KEY;

    // 1. HIGHEST PRIORITY: Support base64-encoded Service Account JSON (immune to newline/quote escaping in Vercel)
    const b64ServiceAccount = process.env.FIREBASE_SERVICE_ACCOUNT_BASE64;
    if (b64ServiceAccount && b64ServiceAccount.trim().length > 100) {
      try {
        const decoded = Buffer.from(b64ServiceAccount.trim(), "base64").toString("utf8");
        const parsed = JSON.parse(decoded);
        if (parsed.client_email && parsed.private_key) {
          clientEmail = parsed.client_email;
          rawPrivateKey = parsed.private_key;
          if (parsed.project_id) projectId = parsed.project_id;
        }
      } catch (_e) {
        console.warn("Failed to decode FIREBASE_SERVICE_ACCOUNT_BASE64", _e);
      }
    }

    const b64PrivateKey = process.env.FIREBASE_PRIVATE_KEY_BASE64;
    if (b64PrivateKey && b64PrivateKey.trim().length > 100) {
      try {
        const decoded = Buffer.from(b64PrivateKey.trim(), "base64").toString("utf8");
        if (decoded.includes("PRIVATE KEY")) {
          rawPrivateKey = decoded;
        }
      } catch (_e) {}
    }

    // Check if full JSON service account was provided in an env variable
    const serviceAccountJson = process.env.FIREBASE_SERVICE_ACCOUNT_KEY || process.env.GOOGLE_APPLICATION_CREDENTIALS_JSON || process.env.FIREBASE_SERVICE_ACCOUNT || process.env.FIREBASE_SERVICE_ACCOUNT_JSON || process.env.SERVICE_ACCOUNT_JSON;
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
