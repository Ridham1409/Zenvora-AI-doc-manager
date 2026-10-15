import { NextRequest } from "next/server";
import { verifyAdminRequest } from "@/lib/auth/admin-auth";
import { errorResponse, successResponse } from "@/lib/api/response";

export const dynamic = "force-dynamic";

export async function GET(req: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(req);

    if (!authResult.authorized) {
      return errorResponse(
        authResult.error || "Unauthorized access",
        authResult.status,
        authResult.detail
      );
    }

    return successResponse({
      user: authResult.user,
      authorizedAt: new Date().toISOString(),
    });
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : String(err);
    return errorResponse("Internal server error during authentication verification", 500, msg);
  }
}
