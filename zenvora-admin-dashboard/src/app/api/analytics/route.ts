import { NextRequest } from "next/server";
import { verifyAdminRequest } from "@/lib/auth/admin-auth";
import { errorResponse, successResponse } from "@/lib/api/response";

export const dynamic = "force-dynamic";

export async function GET(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
  }

  const ga4PropertyId = process.env.GA4_PROPERTY_ID;
  const url = new URL(req.url);
  const isMockRequested = url.searchParams.get("mock") === "true";

  if (!ga4PropertyId && (!isMockRequested || process.env.NODE_ENV === "production")) {
    return successResponse({
      status: "not_connected",
      message: "Google Analytics 4 Property ID is not configured.",
      missingKeys: ["GA4_PROPERTY_ID"],
      data: null,
    });
  }

  if (isMockRequested && process.env.NODE_ENV !== "production") {
    // Development preview dataset (clearly labeled)
    return successResponse({
      status: "mock_preview",
      message: "Sample preview metrics for UI layout validation (Not production data).",
      propertyId: "GA4-PREVIEW-MOCK",
      metrics: {
        activeUsers30d: 14250,
        newUsers30d: 4890,
        sessions30d: 58200,
        avgSessionDurationSec: 184,
        events: [
          { name: "document_scanned", count: 48900 },
          { name: "pdf_exported", count: 28400 },
          { name: "ocr_completed", count: 19800 },
          { name: "folder_created", count: 7100 },
          { name: "app_lock_enabled", count: 3200 },
        ],
      },
    });
  }

  // GA4 Data API integration placeholder for Step 2
  return successResponse({
    status: "not_connected",
    message: "Google Analytics Data API credentials pending setup.",
    missingKeys: ["GA4_PROPERTY_ID"],
    data: null,
  });
}
