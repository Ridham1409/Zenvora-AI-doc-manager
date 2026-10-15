import { NextRequest } from "next/server";
import { verifyAdminRequest } from "@/lib/auth/admin-auth";
import { errorResponse, successResponse } from "@/lib/api/response";
import { CONSOLE_DEEP_LINKS } from "@/lib/firebase/config";

export const dynamic = "force-dynamic";

export async function GET(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
  }

  const hasConfig = Boolean(
    process.env.ADMOB_PUBLISHER_ID &&
    process.env.ADMOB_CLIENT_ID &&
    process.env.ADMOB_CLIENT_SECRET &&
    process.env.ADMOB_REFRESH_TOKEN
  );

  const url = new URL(req.url);
  const isMockRequested = url.searchParams.get("mock") === "true";

  if (!hasConfig && (!isMockRequested || process.env.NODE_ENV === "production")) {
    const missingKeys: string[] = [];
    if (!process.env.ADMOB_PUBLISHER_ID) missingKeys.push("ADMOB_PUBLISHER_ID");
    if (!process.env.ADMOB_CLIENT_ID) missingKeys.push("ADMOB_CLIENT_ID");
    if (!process.env.ADMOB_CLIENT_SECRET) missingKeys.push("ADMOB_CLIENT_SECRET");
    if (!process.env.ADMOB_REFRESH_TOKEN) missingKeys.push("ADMOB_REFRESH_TOKEN");

    return successResponse({
      status: "not_connected",
      message: "AdMob API OAuth credentials are not fully configured.",
      missingKeys,
      portalUrl: CONSOLE_DEEP_LINKS.admob,
      data: null,
    });
  }

  if (isMockRequested && process.env.NODE_ENV !== "production") {
    // Development preview layout validation (clearly labeled)
    return successResponse({
      status: "mock_preview",
      message: "Sample preview AdMob metrics for UI verification (Not actual production revenue).",
      publisherId: "pub-SAMPLE-PREVIEW-ONLY",
      metrics: {
        estimatedEarningsToday: "$14.28",
        estimatedEarningsYesterday: "$22.40",
        estimatedEarningsLast7Days: "$138.90",
        finalizedEarningsLastMonth: "$512.45",
        impressions30d: 48500,
        clicks30d: 970,
        ctr: "2.00%",
        ecpm: "$2.86",
      },
    });
  }

  return successResponse({
    status: "not_connected",
    message: "Official AdMob API OAuth flow scheduled for Step 4 implementation.",
    missingKeys: ["ADMOB_PUBLISHER_ID", "ADMOB_CLIENT_ID", "ADMOB_CLIENT_SECRET", "ADMOB_REFRESH_TOKEN"],
    data: null,
  });
}
