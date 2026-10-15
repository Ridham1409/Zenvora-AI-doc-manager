import { NextRequest } from "next/server";
import { verifyAdminRequest } from "@/lib/auth/admin-auth";
import { errorResponse, successResponse } from "@/lib/api/response";
import { CONSOLE_DEEP_LINKS, ZENVORA_APP_PACKAGE, ZENVORA_PROJECT_ID } from "@/lib/firebase/config";

export const dynamic = "force-dynamic";

export async function GET(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
  }

  return successResponse({
    status: "connected_via_console",
    projectId: ZENVORA_PROJECT_ID,
    appPackage: ZENVORA_APP_PACKAGE,
    consoleUrl: CONSOLE_DEEP_LINKS.crashlytics,
    bigqueryUrl: CONSOLE_DEEP_LINKS.googleCloudBigQuery,
    instructions: {
      step1: "Access real-time crash stack traces and ANRs in the Firebase Crashlytics dashboard.",
      step2: "To query programmatic crash aggregates, configure Firebase Crashlytics BigQuery Export in Google Cloud without exposing raw client logs.",
    },
  });
}
