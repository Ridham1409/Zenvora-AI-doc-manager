import "server-only";
import { NextRequest, NextResponse } from "next/server";
import { getFirebaseAdmin } from "../../../../lib/firebase/admin";
import * as admin from "firebase-admin";

export const dynamic = "force-dynamic";

/**
 * GET /api/cron/dispatch-reminders
 * Automated endpoint callable by Vercel Cron, GitHub Actions, or any external scheduler.
 * Dispatches due expiry reminders & scheduled notifications automatically without requiring PC to be on.
 */
export async function GET(request: NextRequest) {
  // Validate authorization (secret token or cron header)
  const authHeader = request.headers.get("authorization");
  const cronSecret = process.env.CRON_SECRET || "zenvora_cron_secret_2026";
  const isValidCron =
    request.headers.get("x-vercel-cron") === "1" ||
    authHeader === `Bearer ${cronSecret}` ||
    request.nextUrl.searchParams.get("key") === cronSecret;

  if (!isValidCron) {
    return NextResponse.json({ success: false, error: "Unauthorized cron trigger." }, { status: 401 });
  }

  try {
    const adminInit = getFirebaseAdmin();
    const { firestore, isConfigured, app } = adminInit;

    if (!isConfigured || !firestore || !app) {
      return NextResponse.json({ success: false, error: "Firebase Admin is not configured." }, { status: 500 });
    }

    const messaging = admin.messaging(app);
    const now = Date.now();
    let sentCount = 0;
    let failedCount = 0;

    // 1. Process Due Scheduled Notifications
    const dueSnap = await firestore
      .collection("scheduled_notifications")
      .where("status", "==", "pending")
      .where("scheduledFor", "<=", now)
      .limit(50)
      .get();

    for (const doc of dueSnap.docs) {
      const data = doc.data();
      const targetUserIds = data.targetUserIds || [];
      const title = data.title;
      const body = data.body;
      const buttonText = data.buttonText || "Open App";
      const targetUrl = data.targetUrl || "zenvora://home";

      let usersQuery: admin.firestore.Query = firestore.collection("users");
      const userSnap = await usersQuery.get();

      const recipients: { uid: string; fcmToken: string; displayName: string }[] = [];
      userSnap.forEach((uDoc) => {
        const u = uDoc.data();
        if (!u.fcmToken) return;
        if (data.targetType === "specific") {
          if (targetUserIds.includes(uDoc.id)) {
            recipients.push({ uid: uDoc.id, fcmToken: u.fcmToken, displayName: u.name || u.displayName || "User" });
          }
        } else {
          recipients.push({ uid: uDoc.id, fcmToken: u.fcmToken, displayName: u.name || u.displayName || "User" });
        }
      });

      for (const recipient of recipients) {
        try {
          await messaging.send({
            token: recipient.fcmToken,
            notification: { title, body },
            data: {
              title,
              body,
              targetUrl,
              buttonText,
              scheduledAlert: "true",
            },
            android: {
              priority: "high",
              notification: {
                channelId: "document_expiry_channel",
                clickAction: "FLUTTER_NOTIFICATION_CLICK",
              },
            },
          });
          sentCount++;
        } catch {
          failedCount++;
        }
      }

      await doc.ref.update({
        status: "sent",
        sentAt: now,
        actualSentCount: recipients.length,
      });
    }

    // 2. Scan and Dispatch Document Expiry Checkpoints Due Today
    const todayStr = new Date().toISOString().split("T")[0]; // YYYY-MM-DD
    const remindersSnap = await firestore.collectionGroup("reminders").get();

    for (const rDoc of remindersSnap.docs) {
      const r = rDoc.data();
      if (r.isDismissed) continue;
      const checkpoints = r.scheduledMessages || [];
      let updated = false;

      for (let i = 0; i < checkpoints.length; i++) {
        const cp = checkpoints[i];
        if (cp.status === "scheduled" && (cp.scheduledDateStr === todayStr || cp.scheduledAt <= now)) {
          // Find target user's FCM token
          const userDoc = await firestore.collection("users").doc(r.userUid).get();
          const fcmToken = userDoc.data()?.fcmToken;

          if (fcmToken) {
            try {
              await messaging.send({
                token: fcmToken,
                notification: {
                  title: cp.title || `⚠️ Document Expiry Alert — ${r.documentTitle}`,
                  body: cp.body || `Your document "${r.documentTitle}" is expiring soon.`,
                },
                data: {
                  title: cp.title || "Document Expiry Alert",
                  body: cp.body || "",
                  documentId: r.documentId || "",
                  targetUrl: "zenvora://home",
                  buttonText: "Renew Document",
                },
                android: {
                  priority: "high",
                  notification: {
                    channelId: "document_expiry_channel",
                  },
                },
              });
              cp.status = "sent";
              cp.sentAt = now;
              sentCount++;
            } catch {
              failedCount++;
            }
          } else {
            cp.status = "skipped_no_token";
          }
          updated = true;
        }
      }

      if (updated) {
        await rDoc.ref.update({ scheduledMessages: checkpoints });
      }
    }

    return NextResponse.json({
      success: true,
      timestamp: now,
      sentCount,
      failedCount,
      message: `Automated cron dispatch completed. Sent: ${sentCount}, Failed: ${failedCount}.`,
    });
  } catch (error: any) {
    return NextResponse.json({ success: false, error: error.message }, { status: 500 });
  }
}
