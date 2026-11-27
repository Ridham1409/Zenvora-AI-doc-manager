import { NextRequest, NextResponse } from "next/server";
import { getFirebaseAdmin } from "@/lib/firebase/admin";
import { verifyAdminRequest } from "@/lib/auth/admin-auth";
import { errorResponse, successResponse } from "@/lib/api/response";
import * as admin from "firebase-admin";

export const dynamic = "force-dynamic";

export interface ScheduledNotificationItem {
  id: string;
  title: string;
  body: string;
  targetType: string;
  targetUserIds?: string[];
  buttonText?: string;
  targetUrl?: string;
  scheduledFor: number;
  scheduledDateStr: string;
  actionType: string;
  status: "pending" | "sent" | "cancelled" | "failed";
  createdAt: number;
  sentAt?: number;
  sentCount?: number;
  failedCount?: number;
  totalRecipients?: number;
  error?: string;
}

export async function GET(request: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(request);
    if (!authResult.authorized) {
      return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
    }

    const adminInit = getFirebaseAdmin();
    const { firestore, isConfigured } = adminInit;
    if (!isConfigured || !firestore) {
      return errorResponse("Firebase Admin is not configured", 500);
    }

    const snapshot = await firestore
      .collection("scheduled_notifications")
      .orderBy("scheduledFor", "desc")
      .limit(50)
      .get();

    const items: ScheduledNotificationItem[] = [];
    snapshot.forEach((doc) => {
      const d = doc.data();
      items.push({
        id: doc.id,
        title: d.title || "",
        body: d.body || "",
        targetType: d.targetType || "all",
        targetUserIds: Array.isArray(d.targetUserIds) ? d.targetUserIds : [],
        buttonText: d.buttonText || undefined,
        targetUrl: d.targetUrl || undefined,
        scheduledFor: Number(d.scheduledFor || 0),
        scheduledDateStr: d.scheduledDateStr || new Date(Number(d.scheduledFor || 0)).toLocaleString("en-IN"),
        actionType: d.actionType || "general",
        status: (d.status as any) || "pending",
        createdAt: Number(d.createdAt || Date.now()),
        sentAt: d.sentAt ? Number(d.sentAt) : undefined,
        sentCount: d.sentCount !== undefined ? Number(d.sentCount) : undefined,
        failedCount: d.failedCount !== undefined ? Number(d.failedCount) : undefined,
        totalRecipients: d.totalRecipients !== undefined ? Number(d.totalRecipients) : undefined,
        error: d.error || undefined,
      });
    });

    return successResponse({ scheduled: items, count: items.length });
  } catch (err: any) {
    return errorResponse(err.message || "Failed to load scheduled notifications", 500);
  }
}

export async function POST(request: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(request);
    if (!authResult.authorized) {
      return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
    }

    const body = await request.json();
    const {
      title,
      body: notifBody,
      targetType = "all",
      targetUserIds,
      buttonText,
      targetUrl,
      scheduledFor,
      actionType = "general",
    } = body;

    if (!title || !notifBody) {
      return errorResponse("Title and body are required", 400);
    }

    const targetTime = Number(scheduledFor);
    if (!targetTime || isNaN(targetTime) || targetTime <= Date.now()) {
      return errorResponse("scheduledFor must be a valid future timestamp (in milliseconds)", 400);
    }

    const adminInit = getFirebaseAdmin();
    const { firestore, isConfigured } = adminInit;
    if (!isConfigured || !firestore) {
      return errorResponse("Firebase Admin is not configured", 500);
    }

    const docRef = await firestore.collection("scheduled_notifications").add({
      title,
      body: notifBody,
      targetType,
      targetUserIds: Array.isArray(targetUserIds) ? targetUserIds : [],
      buttonText: buttonText || null,
      targetUrl: targetUrl || null,
      scheduledFor: targetTime,
      scheduledDateStr: new Date(targetTime).toLocaleString("en-IN"),
      actionType,
      status: "pending",
      createdAt: Date.now(),
    });

    return successResponse({
      id: docRef.id,
      scheduledFor: targetTime,
      scheduledDateStr: new Date(targetTime).toLocaleString("en-IN"),
      message: `Notification scheduled for ${new Date(targetTime).toLocaleString("en-IN")}`,
    });
  } catch (err: any) {
    return errorResponse(err.message || "Failed to schedule notification", 500);
  }
}

export async function DELETE(request: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(request);
    if (!authResult.authorized) {
      return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
    }

    const { searchParams } = new URL(request.url);
    let id = searchParams.get("id");
    if (!id) {
      const body = await request.json().catch(() => ({}));
      id = body.id;
    }

    if (!id) {
      return errorResponse("Notification ID is required", 400);
    }

    const adminInit = getFirebaseAdmin();
    const { firestore, isConfigured } = adminInit;
    if (!isConfigured || !firestore) {
      return errorResponse("Firebase Admin is not configured", 500);
    }

    await firestore.collection("scheduled_notifications").doc(id).update({
      status: "cancelled",
      cancelledAt: Date.now(),
    });

    return successResponse({ id, message: "Scheduled notification cancelled successfully." });
  } catch (err: any) {
    return errorResponse(err.message || "Failed to cancel scheduled notification", 500);
  }
}

/**
 * PUT: Worker / Dispatcher endpoint.
 * Dispatches any notification in 'scheduled_notifications' where status == 'pending' and scheduledFor <= now.
 */
export async function PUT(request: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(request);
    if (!authResult.authorized) {
      return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
    }

    const adminInit = getFirebaseAdmin();
    const { firestore, app, isConfigured } = adminInit;
    if (!isConfigured || !firestore || !app) {
      return errorResponse("Firebase Admin is not configured", 500);
    }

    const now = Date.now();
    const dueSnapshot = await firestore
      .collection("scheduled_notifications")
      .where("status", "==", "pending")
      .where("scheduledFor", "<=", now)
      .limit(10)
      .get();

    if (dueSnapshot.empty) {
      return successResponse({ dispatchedCount: 0, message: "No scheduled notifications are currently due." });
    }

    const messaging = admin.messaging(app);
    let totalDispatched = 0;

    for (const doc of dueSnapshot.docs) {
      const d = doc.data();
      const docId = doc.id;

      // Mark as processing
      await firestore.collection("scheduled_notifications").doc(docId).update({
        status: "processing",
        processingStartedAt: Date.now(),
      });

      try {
        // Query users based on targetType
        let usersQuery: admin.firestore.Query = firestore.collection("users");
        const usersSnap = await usersQuery.get();

        const recipients: Array<{ uid: string; fcmToken: string; displayName: string }> = [];
        const sevenDaysMs = 7 * 24 * 60 * 60 * 1000;

        usersSnap.forEach((uDoc) => {
          const u = uDoc.data();
          const fcmToken = u.fcmToken;
          if (!fcmToken) return;

          const lastActiveAt = u.lastActiveAt || 0;
          const displayName = u.name || u.displayName || "Zenvora User";

          if (d.targetType === "specific") {
            const targetIds = Array.isArray(d.targetUserIds) ? d.targetUserIds : [];
            if (targetIds.includes(uDoc.id)) {
              recipients.push({ uid: uDoc.id, fcmToken, displayName });
            }
          } else if (d.targetType === "inactive") {
            if (now - lastActiveAt >= sevenDaysMs) {
              recipients.push({ uid: uDoc.id, fcmToken, displayName });
            }
          } else {
            recipients.push({ uid: uDoc.id, fcmToken, displayName });
          }
        });

        let successCount = 0;
        let failCount = 0;

        const sendPromises = recipients.map(async (r) => {
          const cleanImageUrl = typeof d.imageUrl === "string" && d.imageUrl.startsWith("https://") ? d.imageUrl : undefined;
          const resolvedBannerStyle = d.bannerStyle || (cleanImageUrl ? "banner" : "standard");
          const message: admin.messaging.Message = {
            token: r.fcmToken,
            notification: {
              title: d.title,
              body: d.body,
              ...(cleanImageUrl ? { imageUrl: cleanImageUrl } : {}),
            },
            data: {
              title: d.title,
              body: d.body,
              actionType: d.actionType || "general",
              ...(d.buttonText ? { buttonText: d.buttonText } : {}),
              ...(d.targetUrl ? { targetUrl: d.targetUrl, actionUrl: d.targetUrl } : {}),
              ...(cleanImageUrl ? { imageUrl: cleanImageUrl, bannerStyle: resolvedBannerStyle } : {}),
              timestamp: Date.now().toString(),
            },
            android: {
              priority: "high",
              notification: {
                channelId: "zenvora_notifications_channel",
                sound: "default",
                priority: "max",
                ...(cleanImageUrl ? { imageUrl: cleanImageUrl } : {}),
              },
            },
          };

          try {
            await messaging.send(message);
            successCount++;
            await firestore
              .collection("users")
              .doc(r.uid)
              .collection("notifications")
              .add({
                title: d.title,
                message: d.body,
                type: d.actionType || "general",
                buttonText: d.buttonText || null,
                targetUrl: d.targetUrl || null,
                imageUrl: cleanImageUrl || null,
                bannerStyle: resolvedBannerStyle,
                timestamp: Date.now(),
                isRead: false,
              })
              .catch(() => {});
          } catch {
            failCount++;
          }
        });

        await Promise.allSettled(sendPromises);

        await firestore.collection("scheduled_notifications").doc(docId).update({
          status: "sent",
          sentAt: Date.now(),
          sentCount: successCount,
          failedCount: failCount,
          totalRecipients: recipients.length,
        });

        totalDispatched++;
      } catch (itemErr: any) {
        await firestore.collection("scheduled_notifications").doc(docId).update({
          status: "failed",
          error: itemErr.message || "Dispatch failed",
        });
      }
    }

    return successResponse({
      dispatchedCount: totalDispatched,
      message: `Processed and dispatched ${totalDispatched} scheduled notification(s).`,
    });
  } catch (err: any) {
    return errorResponse(err.message || "Failed to dispatch scheduled notifications", 500);
  }
}
