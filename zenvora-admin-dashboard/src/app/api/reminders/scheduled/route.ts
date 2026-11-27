import "server-only";
import { NextRequest } from "next/server";
import { verifyAdminRequest } from "../../../../lib/auth/admin-auth";
import { getFirebaseAdmin } from "../../../../lib/firebase/admin";
import { successResponse, errorResponse } from "../../../../lib/api/response";

export const dynamic = "force-dynamic";

export interface GlobalScheduledExpiryAlert {
  reminderId: string;
  userUid: string;
  userName: string;
  userEmail: string;
  documentTitle: string;
  reminderType: string;
  expiryTimestamp: number;
  expiryDateFormatted: string;
  daysBefore: number;
  scheduledAt: number;
  scheduledDateStr: string;
  title: string;
  body: string;
  status: "scheduled" | "sent" | "skipped_past";
}

/**
 * GET /api/reminders/scheduled
 * Aggregates all user-created & OCR-detected document expiry schedules across Firestore
 * so Admins can inspect every upcoming scheduled message, exact trigger date, and target user.
 */
export async function GET(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status || 401);
  }

  try {
    const adminInit = getFirebaseAdmin();
    if (!adminInit.firestore) {
      return successResponse({ alerts: [], remindersCount: 0 });
    }

    // Use unordered collectionGroup query + JS sort to avoid requiring a custom Firestore composite index
    const snap = await adminInit.firestore.collectionGroup("reminders").limit(250).get();

    const alerts: GlobalScheduledExpiryAlert[] = [];
    let remindersCount = 0;

    for (const doc of snap.docs) {
      const d = doc.data();
      if (d.isDismissed) continue;
      remindersCount++;

      // Parent path is users/{uid}/reminders/{reminderId}
      const userDocRef = doc.ref.parent.parent;
      const userUid = String(d.userUid || userDocRef?.id || "");
      const userName = String(d.userName || "Zenvora User");
      const userEmail = String(d.userEmail || "");
      const documentTitle = String(d.documentTitle || "Document");
      const reminderType = String(d.reminderType || "CUSTOM");
      const expiryTimestamp = Number(d.expiryTimestamp || 0);
      const expiryDateFormatted =
        d.expiryDateFormatted ||
        (expiryTimestamp > 0
          ? new Date(expiryTimestamp).toLocaleDateString("en-IN", {
              day: "numeric",
              month: "short",
              year: "numeric",
            })
          : "--");

      const checkpoints = Array.isArray(d.scheduledMessages) ? d.scheduledMessages : [];
      if (checkpoints.length > 0) {
        for (const cp of checkpoints) {
          alerts.push({
            reminderId: doc.id,
            userUid,
            userName,
            userEmail,
            documentTitle,
            reminderType,
            expiryTimestamp,
            expiryDateFormatted,
            daysBefore: Number(cp.daysBefore ?? 0),
            scheduledAt: Number(cp.scheduledAt ?? expiryTimestamp),
            scheduledDateStr: String(cp.scheduledDateStr || expiryDateFormatted),
            title: String(cp.title || `Expiry Alert: ${documentTitle}`),
            body: String(cp.body || ""),
            status: (cp.status as any) || "scheduled",
          });
        }
      } else {
        alerts.push({
          reminderId: doc.id,
          userUid,
          userName,
          userEmail,
          documentTitle,
          reminderType,
          expiryTimestamp,
          expiryDateFormatted,
          daysBefore: 0,
          scheduledAt: expiryTimestamp,
          scheduledDateStr: expiryDateFormatted,
          title: `Expiry Alert: ${documentTitle}`,
          body: `${reminderType.replace(/_/g, " ")} expires on ${expiryDateFormatted}.`,
          status: expiryTimestamp > Date.now() ? "scheduled" : "skipped_past",
        });
      }
    }

    // Sort upcoming scheduled alerts first, ascending by scheduledAt
    alerts.sort((a, b) => a.scheduledAt - b.scheduledAt);

    return successResponse({ alerts, remindersCount });
  } catch (err: any) {
    return errorResponse(err?.message || "Failed to fetch global reminder schedules", 500);
  }
}
