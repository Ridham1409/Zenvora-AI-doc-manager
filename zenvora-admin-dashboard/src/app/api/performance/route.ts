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
    consoleUrl: CONSOLE_DEEP_LINKS.performance,
    bigqueryUrl: CONSOLE_DEEP_LINKS.googleCloudBigQuery,
    instructions: {
      step1: "App cold-start latency, frozen frames, and network traces are automatically collected by the Firebase Performance SDK.",
      step2: "View detailed latency percentiles (p50, p90, p95) in the Firebase Console.",
    },
  });
}
