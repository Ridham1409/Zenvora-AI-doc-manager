import "server-only";
import { NextRequest } from "next/server";
import { verifyAdminRequest } from "../../../../lib/auth/admin-auth";
import { getFirebaseAdmin } from "../../../../lib/firebase/admin";
import { successResponse, errorResponse } from "../../../../lib/api/response";

export const dynamic = "force-dynamic";

export interface UserChecklistRecord {
  id: string;
  title: string;
  purpose: string;
  totalItems: number;
  readyCount: number;
  missingItems: string[];
  isPinnedToHome: boolean;
  createdAt?: number;
  updatedAt?: number;
}

export async function GET(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status || 401);
  }

  const uid = req.nextUrl.searchParams.get("uid")?.trim();
  if (!uid) {
    return errorResponse("Missing uid parameter", 400);
  }

  try {
    const adminInit = getFirebaseAdmin();
    if (!adminInit.firestore) {
      return successResponse({ checklists: [] });
    }

    const snap = await adminInit.firestore
      .collection("users")
      .doc(uid)
      .collection("checklists")
      .orderBy("updatedAt", "desc")
      .get();

    const checklists: UserChecklistRecord[] = snap.docs.map((doc) => {
      const d = doc.data();
      return {
        id: doc.id,
        title: String(d.title || "Checklist"),
        purpose: String(d.purpose || ""),
        totalItems: Number(d.totalItems || 0),
        readyCount: Number(d.readyCount || 0),
        missingItems: Array.isArray(d.missingItems) ? d.missingItems.map(String) : [],
        isPinnedToHome: Boolean(d.isPinnedToHome || false),
        createdAt: d.createdAt ? Number(d.createdAt) : undefined,
        updatedAt: d.updatedAt ? Number(d.updatedAt) : undefined,
      };
    });

    return successResponse({ checklists });
  } catch (err: unknown) {
    return errorResponse(
      err instanceof Error ? err.message : "Failed to fetch user checklists",
      500
    );
  }
}
