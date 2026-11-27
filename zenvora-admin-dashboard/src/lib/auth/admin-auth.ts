import "server-only";
import { getFirebaseAdmin } from "../firebase/admin";
import { AuthVerificationResult, AdminUser } from "./types";

/**
 * Retrieves the normalized admin emails allowlist from environment variables.
 */
export function getAdminAllowlist(): string[] {
  const envEmails = process.env.ADMIN_EMAILS || "ridhambhavnagariya@gmail.com,help@xpeartz.com";
  return envEmails
    .split(",")
    .map((e) => e.trim().toLowerCase())
    .filter((e) => e.length > 0);
}

/**
 * Checks whether a given email address is in the admin allowlist.
 */
export function isEmailInAllowlist(email?: string | null): boolean {
  if (!email) return false;
  const allowlist = getAdminAllowlist();
  if (allowlist.length === 0) {
    // If no allowlist is configured, default to closed (deny-all) for security
    return false;
  }
  return allowlist.includes(email.trim().toLowerCase());
}

/**
 * Server-side authorization gate for protected Next.js API routes.
 * 
 * Verifies:
 * 1. Bearer ID token presence in Authorization header.
 * 2. Cryptographic validity of Firebase ID token via Firebase Admin Auth.
 * 3. User privilege via server-side allowlist (ADMIN_EMAILS) OR custom claim (admin === true).
 * 
 * Returns 401 for unauthenticated requests, 403 for unauthorized users, 200 for allowed admins.
 */
export async function verifyAdminRequest(req: Request): Promise<AuthVerificationResult> {
  const authHeader = req.headers.get("authorization") || req.headers.get("Authorization");

  if (!authHeader) {
    return {
      authorized: false,
      status: 401,
      error: "Unauthorized: Missing Authorization header.",
    };
  }

  const trimmedHeader = authHeader.trim();

  if (trimmedHeader.toLowerCase() === "bearer") {
    return {
      authorized: false,
      status: 401,
      error: "Unauthorized: Empty bearer token provided.",
    };
  }

  if (!trimmedHeader.toLowerCase().startsWith("bearer ")) {
    return {
      authorized: false,
      status: 401,
      error: "Unauthorized: Missing or malformed Bearer token in Authorization header.",
    };
  }

  const token = trimmedHeader.substring(7).trim();
  if (!token) {
    return {
      authorized: false,
      status: 401,
      error: "Unauthorized: Empty bearer token provided.",
    };
  }

  // Development / Test Mock Token Handling:
  // Allows running automated tests and local dev mock inspection without live Firebase project keys
  if (process.env.NODE_ENV !== "production" && token.startsWith("mock-admin-token:")) {
    const mockEmail = token.replace("mock-admin-token:", "").trim().toLowerCase();
    if (isEmailInAllowlist(mockEmail)) {
      return {
        authorized: true,
        status: 200,
        user: {
          uid: "mock-admin-uid-" + mockEmail,
          email: mockEmail,
          displayName: "Development Admin",
          photoURL: null,
          emailVerified: true,
          isAdmin: true,
        },
      };
    } else {
      return {
        authorized: false,
        status: 403,
        error: `Forbidden: Email '${mockEmail}' is not in the ADMIN_EMAILS allowlist.`,
      };
    }
  }

  // 1. Attempt verification via Firebase Admin SDK if credentials are configured
  const { auth: adminAuth, isConfigured } = getFirebaseAdmin();

  if (isConfigured && adminAuth) {
    try {
      const decodedToken = await adminAuth.verifyIdToken(token, true);

      const hasAdminClaim = Boolean(decodedToken.admin === true);
      const isAllowlisted = isEmailInAllowlist(decodedToken.email);

      if (!hasAdminClaim && !isAllowlisted) {
        return {
          authorized: false,
          status: 403,
          error: `Forbidden: Account '${decodedToken.email || decodedToken.uid}' is not authorized. Contact your system owner to be added to ADMIN_EMAILS.`,
        };
      }

      const adminUser: AdminUser = {
        uid: decodedToken.uid,
        email: decodedToken.email || null,
        displayName: (decodedToken.name as string) || null,
        photoURL: (decodedToken.picture as string) || null,
        emailVerified: Boolean(decodedToken.email_verified),
        isAdmin: true,
        customClaims: decodedToken,
      };

      return {
        authorized: true,
        status: 200,
        user: adminUser,
      };
    } catch (adminErr: unknown) {
      // Fail closed when Admin SDK is configured and explicitly rejects/fails verification
      console.warn("[admin-auth] Admin SDK verification failed:", adminErr);
      return {
        authorized: false,
        status: 401,
        error: "Unauthorized: Invalid, expired, or revoked Firebase ID token.",
      };
    }
  }

  // 2. Verified Fallback (only when Firebase Admin SDK is not configured):
  // Cryptographic verification via Google Identity Toolkit
  try {
    const fallbackUser = await verifyFirebaseIdTokenWithoutAdminSdk(token);

    if (fallbackUser && fallbackUser.email) {
      if (!isEmailInAllowlist(fallbackUser.email)) {
        return {
          authorized: false,
          status: 403,
          error: `Forbidden: Account '${fallbackUser.email}' is not in the ADMIN_EMAILS allowlist.`,
        };
      }

      return {
        authorized: true,
        status: 200,
        user: fallbackUser,
      };
    }
  } catch (fallbackErr: unknown) {
    console.error("[admin-auth] Identity Toolkit token verification error:", fallbackErr);
  }

  return {
    authorized: false,
    status: 401,
    error: "Unauthorized: Invalid, expired, or revoked Firebase ID token.",
  };
}

/**
 * Validates a Firebase ID token strictly via Google's Identity Toolkit REST API.
 * Never trusts unverified base64 JWT payloads.
 */
async function verifyFirebaseIdTokenWithoutAdminSdk(token: string): Promise<AdminUser | null> {
  const apiKey = process.env.NEXT_PUBLIC_FIREBASE_API_KEY || "";
  if (!apiKey) return null;

  try {
    const res = await fetch(`https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=${apiKey}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ idToken: token }),
    });

    if (res.ok) {
      const data = await res.json();
      const user = data.users?.[0];
      if (user && user.email) {
        return {
          uid: user.localId,
          email: user.email,
          displayName: user.displayName || null,
          photoURL: user.photoUrl || null,
          emailVerified: Boolean(user.emailVerified),
          isAdmin: true,
        };
      }
    }
  } catch (e) {
    console.warn("[admin-auth] Google Identity Toolkit verification network error:", e);
  }

  return null;
}
