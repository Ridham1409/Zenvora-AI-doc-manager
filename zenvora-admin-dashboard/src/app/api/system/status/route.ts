import { NextRequest } from "next/server";
import { verifyAdminRequest, getAdminAllowlist } from "@/lib/auth/admin-auth";
import { getFirebaseAdmin } from "@/lib/firebase/admin";
import { errorResponse, successResponse } from "@/lib/api/response";
import { CONSOLE_DEEP_LINKS, ZENVORA_APP_PACKAGE, ZENVORA_PROJECT_ID } from "@/lib/firebase/config";
import { SystemServiceStatus } from "@/lib/auth/types";

export const dynamic = "force-dynamic";

export async function GET(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
  }

  const adminInit = getFirebaseAdmin();
  const allowlist = getAdminAllowlist();

  // Inspect environment flags without exposing secret values
  const hasFirebaseAdminKey = Boolean(process.env.FIREBASE_PRIVATE_KEY && process.env.FIREBASE_CLIENT_EMAIL);
  const hasGa4Property = Boolean(process.env.GA4_PROPERTY_ID);
  const hasAdmobConfig = Boolean(
    process.env.ADMOB_PUBLISHER_ID &&
    process.env.ADMOB_CLIENT_ID &&
    process.env.ADMOB_CLIENT_SECRET &&
    process.env.ADMOB_REFRESH_TOKEN
  );

  const services: SystemServiceStatus[] = [
    {
      id: "firebase-admin",
      name: "Firebase Admin Authentication",
      status: "connected",
      statusText: adminInit.isConfigured ? "Active (Service Account)" : "Active (Google Identity Toolkit)",
      description: "Server-side token verification and administrator allowlist authorization.",
      deepLink: CONSOLE_DEEP_LINKS.authentication,
      configuredEnvKeys: hasFirebaseAdminKey ? ["FIREBASE_CLIENT_EMAIL", "FIREBASE_PRIVATE_KEY"] : ["NEXT_PUBLIC_FIREBASE_API_KEY"],
      missingEnvKeys: hasFirebaseAdminKey ? [] : ["FIREBASE_CLIENT_EMAIL", "FIREBASE_PRIVATE_KEY"],
      lastChecked: new Date().toISOString(),
    },
    {
      id: "google-analytics",
      name: "Google Analytics 4 (GA4)",
      status: hasGa4Property && adminInit.isConfigured ? "connected" : "not_connected",
      statusText: hasGa4Property ? "Ready for Data API Reporting" : "Property ID Required",
      description: "Aggregated user growth, sessions, active users, and app events telemetry.",
      deepLink: CONSOLE_DEEP_LINKS.analytics,
      configuredEnvKeys: hasGa4Property ? ["GA4_PROPERTY_ID"] : [],
      missingEnvKeys: hasGa4Property ? [] : ["GA4_PROPERTY_ID"],
      lastChecked: new Date().toISOString(),
    },
    {
      id: "crashlytics",
      name: "Firebase Crashlytics",
      status: "connected",
      statusText: "Integrated via Console Deep-Link",
      description: "Crash-free users rate, fatal crashes, ANR diagnostics, and stack traces.",
      deepLink: CONSOLE_DEEP_LINKS.crashlytics,
      configuredEnvKeys: ["NEXT_PUBLIC_FIREBASE_PROJECT_ID"],
      missingEnvKeys: [],
      lastChecked: new Date().toISOString(),
    },
    {
      id: "performance",
      name: "Firebase Performance Monitoring",
      status: "connected",
      statusText: "Integrated via Console Deep-Link",
      description: "App cold start, screen rendering frame rates, and network request traces.",
      deepLink: CONSOLE_DEEP_LINKS.performance,
      configuredEnvKeys: ["NEXT_PUBLIC_FIREBASE_PROJECT_ID"],
      missingEnvKeys: [],
      lastChecked: new Date().toISOString(),
    },
    {
      id: "admob",
      name: "Google AdMob Reporting",
      status: hasAdmobConfig ? "connected" : "not_connected",
      statusText: hasAdmobConfig ? "OAuth Ready" : "OAuth Setup Required",
      description: "Direct publisher revenue reports, impressions, eCPM, and click-through rates.",
      deepLink: CONSOLE_DEEP_LINKS.admob,
      configuredEnvKeys: [
        ...(process.env.ADMOB_PUBLISHER_ID ? ["ADMOB_PUBLISHER_ID"] : []),
        ...(process.env.ADMOB_CLIENT_ID ? ["ADMOB_CLIENT_ID"] : []),
        ...(process.env.ADMOB_CLIENT_SECRET ? ["ADMOB_CLIENT_SECRET"] : []),
        ...(process.env.ADMOB_REFRESH_TOKEN ? ["ADMOB_REFRESH_TOKEN"] : []),
      ],
      missingEnvKeys: [
        ...(!process.env.ADMOB_PUBLISHER_ID ? ["ADMOB_PUBLISHER_ID"] : []),
        ...(!process.env.ADMOB_CLIENT_ID ? ["ADMOB_CLIENT_ID"] : []),
        ...(!process.env.ADMOB_CLIENT_SECRET ? ["ADMOB_CLIENT_SECRET"] : []),
        ...(!process.env.ADMOB_REFRESH_TOKEN ? ["ADMOB_REFRESH_TOKEN"] : []),
      ],
      lastChecked: new Date().toISOString(),
    },
  ];

  return successResponse({
    environment: process.env.NODE_ENV || "development",
    projectId: ZENVORA_PROJECT_ID,
    appPackage: ZENVORA_APP_PACKAGE,
    allowlistCount: allowlist.length,
    allowlistedEmails: allowlist,
    services,
  });
}
