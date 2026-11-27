import "server-only";
import { NextRequest } from "next/server";
import { verifyAdminRequest } from "../../../../lib/auth/admin-auth";
import { getFirebaseAdmin } from "../../../../lib/firebase/admin";
import { successResponse, errorResponse } from "../../../../lib/api/response";

export const dynamic = "force-dynamic";

export interface ScheduledCheckpointRecord {
  daysBefore: number;
  scheduledAt: number;
  scheduledDateStr: string;
  title: string;
  body: string;
  status: "scheduled" | "sent" | "skipped_past";
}

export interface UserReminderRecord {
  id: string;
  documentId: string;
  documentTitle: string;
  reminderType: string;
  expiryTimestamp: number;
  expiryDateFormatted?: string;
  scheduledMessages?: ScheduledCheckpointRecord[];
  isDismissed?: boolean;
  createdAt?: number;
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
      return successResponse({ reminders: [] });
    }

    const snap = await adminInit.firestore
      .collection("users")
      .doc(uid)
      .collection("reminders")
      .orderBy("expiryTimestamp", "asc")
      .get();

    const reminders: UserReminderRecord[] = snap.docs
      .map((doc) => {
        const d = doc.data();
        return {
          id: doc.id,
          documentId: String(d.documentId || ""),
          documentTitle: String(d.documentTitle || "Untitled Document"),
          reminderType: String(d.reminderType || "CUSTOM"),
          expiryTimestamp: Number(d.expiryTimestamp || 0),
          expiryDateFormatted: d.expiryDateFormatted ? String(d.expiryDateFormatted) : undefined,
          scheduledMessages: Array.isArray(d.scheduledMessages) ? d.scheduledMessages : [],
          isDismissed: Boolean(d.isDismissed || false),
          createdAt: d.createdAt ? Number(d.createdAt) : undefined,
        };
      })
      .filter((r) => !r.isDismissed);

    return successResponse({ reminders });
  } catch (err: any) {
    return errorResponse(err?.message || "Failed to fetch user reminders", 500);
  }
}
