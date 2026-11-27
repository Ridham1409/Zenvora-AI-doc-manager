import "server-only";
import { NextRequest } from "next/server";
import { verifyAdminRequest } from "../../../lib/auth/admin-auth";
import { getFirebaseAdmin } from "../../../lib/firebase/admin";
import { successResponse, errorResponse } from "../../../lib/api/response";

export const dynamic = "force-dynamic";

export interface FlatReminderItem {
  reminderId: string;
  uid: string;
  userName: string;
  userEmail: string;
  userPhone: string;
  documentTitle: string;
  reminderType: string;
  expiryTimestamp: number;
  expiryDateFormatted: string;
  daysRemaining: number;
  isPinnedToHome: boolean;
  createdAt: number;
}

export async function GET(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status || 401);
  }

  try {
    const adminInit = getFirebaseAdmin();
    if (!adminInit.firestore) {
      return successResponse({ reminders: [] });
    }

    const now = Date.now();
    const reminders: FlatReminderItem[] = [];

    // 1. Primary: Aggregate from users collection where activeReminders are stored
    const usersSnap = await adminInit.firestore.collection("users").get();

    for (const doc of usersSnap.docs) {
      const u = doc.data();
      const uid = doc.id;
      const userName = u.name || u.displayName || "Anonymous User";
      const userEmail = u.email || "";
      const userPhone = u.phoneNumber || "";

      // Check user document's activeReminders array
      if (Array.isArray(u.activeReminders)) {
        for (const r of u.activeReminders) {
          const expTs = Number(r.expiryTimestamp || 0);
          if (expTs > 0) {
            const daysRemaining = Math.ceil((expTs - now) / (1000 * 60 * 60 * 24));
            reminders.push({
              reminderId: String(r.reminderId || `${uid}-${r.documentTitle}`),
              uid,
              userName,
              userEmail,
              userPhone,
              documentTitle: String(r.documentTitle || "Untitled Document"),
              reminderType: String(r.reminderType || "CUSTOM"),
              expiryTimestamp: expTs,
              expiryDateFormatted: String(r.expiryDateFormatted || new Date(expTs).toLocaleDateString()),
              daysRemaining,
              isPinnedToHome: Boolean(r.isPinnedToHome),
              createdAt: Number(r.createdAt || 0),
            });
          }
        }
      }
    }

    // 2. Fallback: If array had 0, check subcollections via collectionGroup
    if (reminders.length === 0) {
      try {
        const subSnap = await adminInit.firestore
          .collectionGroup("reminders")
          .limit(150)
          .get();

        subSnap.docs.forEach((doc) => {
          const r = doc.data();
          const expTs = Number(r.expiryTimestamp || 0);
          if (expTs > 0 && !r.isDismissed) {
            const userDocRef = doc.ref.parent.parent;
            const uid = userDocRef ? userDocRef.id : "unknown";
            const daysRemaining = Math.ceil((expTs - now) / (1000 * 60 * 60 * 24));

            reminders.push({
              reminderId: doc.id,
              uid,
              userName: "User (" + uid.slice(0, 6) + ")",
              userEmail: "",
              userPhone: "",
              documentTitle: String(r.documentTitle || "Untitled Document"),
              reminderType: String(r.reminderType || "CUSTOM"),
              expiryTimestamp: expTs,
              expiryDateFormatted: String(r.expiryDateFormatted || new Date(expTs).toLocaleDateString()),
              daysRemaining,
              isPinnedToHome: Boolean(r.isPinnedToHome),
              createdAt: Number(r.createdAt || 0),
            });
          }
        });
      } catch (subErr) {
        // collectionGroup might require an index, safely catch
        console.warn("collectionGroup reminders query skipped:", subErr);
      }
    }

    // Sort: most urgent first (ascending expiry timestamp)
    reminders.sort((a, b) => a.expiryTimestamp - b.expiryTimestamp);

    return successResponse({ reminders });
  } catch (err: any) {
    return errorResponse(err?.message || "Failed to fetch all reminders", 500);
  }
}
