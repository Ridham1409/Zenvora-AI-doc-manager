export interface AdminUser {
  uid: string;
  email: string | null;
  displayName: string | null;
  photoURL: string | null;
  emailVerified: boolean;
  isAdmin: boolean;
  customClaims?: Record<string, unknown>;
}

export interface AuthVerificationResult {
  authorized: boolean;
  status: 200 | 401 | 403 | 500;
  user?: AdminUser;
  error?: string;
  detail?: string;
}

export type ConnectionStatus = "connected" | "not_connected" | "loading" | "error" | "unconfigured";

export interface SystemServiceStatus {
  name: string;
  id: string;
  status: ConnectionStatus;
  statusText: string;
  description: string;
  deepLink?: string;
  configuredEnvKeys: string[];
  missingEnvKeys: string[];
  lastChecked: string;
}
