import { NextRequest, NextResponse } from "next/server";
import { getFirebaseAdmin } from "@/lib/firebase/admin";
import { verifyAdminRequest } from "@/lib/auth/admin-auth";
import { errorResponse } from "@/lib/api/response";
import * as admin from "firebase-admin";

export const dynamic = "force-dynamic";

function isAllowedNotificationTargetUrl(url?: string): boolean {
  if (!url || !url.trim()) return true;
  const trimmed = url.trim();
  return (
    trimmed.startsWith("https://") ||
    trimmed.startsWith("zenvora://") ||
    trimmed.startsWith("market://details?id=com.xpeartz.zenvora")
  );
}

interface SendNotificationBody {
  targetType: "all" | "guests" | "inactive" | "not_default_pdf" | "no_permission" | "stuck_step1" | "stuck_step2" | "stuck_step3" | "rate_us_pending" | "expiring_pro" | "pro_users" | "v8_users" | "outdated_version" | "specific";
  targetUserIds?: string[];
  title: string;
  body: string;
  buttonText?: string;
  targetUrl?: string;
  imageUrl?: string;
  bannerStyle?: "standard" | "banner" | "image";
  useUserNameTemplate?: boolean; // If true, replaces {{name}}, {{credits}}, {{tier}}
  actionType?: "general" | "reminder" | "security" | "update";
  scheduledFor?: number;
}

export async function POST(request: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(request);
    if (!authResult.authorized) {
      return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
    }

    const data: SendNotificationBody = await request.json();
    const { targetType, targetUserIds, title, body, buttonText, targetUrl, imageUrl, bannerStyle, useUserNameTemplate, actionType, scheduledFor } = data;
    const cleanImageUrl = imageUrl?.trim() && imageUrl.trim().startsWith("https://") ? imageUrl.trim() : undefined;
    const resolvedBannerStyle = bannerStyle || (cleanImageUrl ? "banner" : "standard");

    if (!title || !body) {
      return NextResponse.json(
        { success: false, error: "Title and body are required." },
        { status: 400 }
      );
    }

    if (!isAllowedNotificationTargetUrl(targetUrl)) {
      return NextResponse.json(
        { success: false, error: "Invalid targetUrl scheme. Only https://, zenvora://, or Play Store market:// URLs are allowed." },
        { status: 400 }
      );
    }

    const adminInit = getFirebaseAdmin();
    const { firestore, isConfigured, app, statusMessage } = adminInit;

    if (!isConfigured || !firestore || !app) {
      return NextResponse.json(
        {
          success: false,
          error: statusMessage || "Firebase Admin is not configured. Please ensure FIREBASE_CLIENT_EMAIL and FIREBASE_PRIVATE_KEY are set.",
        },
        { status: 500 }
      );
    }

    // If scheduled for future (> 60s from now), save to scheduled_notifications
    if (scheduledFor && Number(scheduledFor) > Date.now() + 60000) {
      const scheduledTime = Number(scheduledFor);
      const docRef = await firestore.collection("scheduled_notifications").add({
        title,
        body,
        buttonText: buttonText || null,
        targetUrl: targetUrl || null,
        imageUrl: cleanImageUrl || null,
        bannerStyle: resolvedBannerStyle,
        targetType,
        targetUserIds: Array.isArray(targetUserIds) ? targetUserIds : [],
        actionType: actionType || "general",
        scheduledFor: scheduledTime,
        scheduledDateStr: new Date(scheduledTime).toLocaleString("en-IN"),
        status: "pending",
        createdAt: Date.now(),
      });

      return NextResponse.json({
        success: true,
        scheduled: true,
        id: docRef.id,
        scheduledFor: scheduledTime,
        scheduledDateStr: new Date(scheduledTime).toLocaleString("en-IN"),
        message: `Notification scheduled for ${new Date(scheduledTime).toLocaleString("en-IN")}`,
      });
    }

    // 1. Fetch target users from Firestore
    let usersQuery: admin.firestore.Query = firestore.collection("users");

    if (targetType === "specific" && targetUserIds && targetUserIds.length > 0) {
      usersQuery = firestore.collection("users");
    }

    const snapshot = await usersQuery.get();
    const now = Date.now();
    const sevenDaysMs = 7 * 24 * 60 * 60 * 1000;

    interface Recipient {
      uid: string;
      fcmToken: string;
      displayName: string;
      credits: number;
      tier: string;
    }

    const recipients: Recipient[] = [];

    snapshot.forEach((doc) => {
      const u = doc.data();
      const fcmToken = u.fcmToken;
      const lastActiveAt = u.lastActiveAt || 0;
      const displayName = u.displayName || u.customDisplayName || "Zenvora User";
      const credits = Number(u.creditsBalance ?? 0);
      const tier = u.subscriptionTier || (u.isPremium ? "Pro" : "Free");

      if (!fcmToken) return; // Skip users without token

      if (targetType === "guests") {
        if (u.isGuest === true || u.authProvider === "guest") {
          recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
        }
      } else if (targetType === "inactive") {
        if (now - lastActiveAt >= sevenDaysMs) {
          recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
        }
      } else if (targetType === "v8_users" || targetType === "outdated_version") {
        const ver = (u.appVersion || u.versionName || u.version || "").toString().toLowerCase();
        // Check if version is 8 / 1.0.8 or older than 9 / 1.0.9
        const isV8 = ver.includes("1.0.8") || ver === "8" || ver.includes("v8");
        const isOutdated = !ver.includes("1.0.9") && !ver.includes("v9") && ver !== "9";
        if (isV8 || isOutdated) {
          recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
        }
      } else if (targetType === "not_default_pdf" || targetType === "stuck_step2") {
        if (u.isDefaultPdfViewer !== true && u.questDefaultPdfClaimed !== true) {
          recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
        }
      } else if (targetType === "no_permission" || targetType === "stuck_step1") {
        if (u.hasNotificationPermission !== true && u.questNotificationClaimed !== true) {
          recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
        }
      } else if (targetType === "stuck_step3") {
        if (u.questRateUsClaimed !== true) {
          recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
        }
      } else if (targetType === "rate_us_pending") {
        if (u.questRateUsStatus === "PENDING_REVIEW") {
          recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
        }
      } else if (targetType === "expiring_pro") {
        const expiresAt = Number(u.subscriptionExpiresAt || 0);
        const isExpiring = expiresAt > now && (expiresAt - now) <= 7 * 24 * 3600 * 1000;
        const isExpired = expiresAt > 0 && expiresAt <= now;
        if (isExpiring || isExpired) {
          recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
        }
      } else if (targetType === "pro_users") {
        const uTier = u.subscriptionTier || (u.isPremium ? "pro_monthly" : "free");
        if (uTier !== "free") {
          recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
        }
      } else if (targetType === "specific") {
        if (!targetUserIds || targetUserIds.includes(doc.id)) {
          recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
        }
      } else {
        recipients.push({ uid: doc.id, fcmToken, displayName, credits, tier });
      }
    });

    if (recipients.length === 0) {
      return NextResponse.json({
        success: true,
        sentCount: 0,
        message: "No users with active push notification tokens matched the target criteria.",
      });
    }

    // 2. Dispatch Push Notifications via Firebase Cloud Messaging
    const messaging = admin.messaging(app);
    let successCount = 0;
    let failureCount = 0;

    // Send messages (individual personalized payloads if useUserNameTemplate, else multicast)
    const sendPromises = recipients.map(async (recipient) => {
      let personalizedTitle = title;
      let personalizedBody = body;

      if (useUserNameTemplate) {
        personalizedTitle = personalizedTitle
          .replace(/\{\{name\}\}/gi, recipient.displayName)
          .replace(/\{\{credits\}\}/gi, String(recipient.credits))
          .replace(/\{\{tier\}\}/gi, recipient.tier);
        personalizedBody = personalizedBody
          .replace(/\{\{name\}\}/gi, recipient.displayName)
          .replace(/\{\{credits\}\}/gi, String(recipient.credits))
          .replace(/\{\{tier\}\}/gi, recipient.tier);
      }

      const dataPayload: Record<string, string> = {
        title: personalizedTitle,
        body: personalizedBody,
        actionType: actionType || "general",
        timestamp: Date.now().toString(),
      };

      if (buttonText) {
        dataPayload.buttonText = buttonText;
      }
      if (targetUrl) {
        dataPayload.targetUrl = targetUrl;
        dataPayload.actionUrl = targetUrl;
      }
      if (cleanImageUrl) {
        dataPayload.imageUrl = cleanImageUrl;
        dataPayload.bannerStyle = resolvedBannerStyle;
      }

      const message: admin.messaging.Message = {
        token: recipient.fcmToken,
        notification: {
          title: personalizedTitle,
          body: personalizedBody,
          ...(cleanImageUrl ? { imageUrl: cleanImageUrl } : {}),
        },
        data: dataPayload,
        android: {
          priority: "high",
          notification: {
            channelId: "zenvora_notifications_channel",
            sound: "default",
            priority: "max",
            defaultVibrateTimings: true,
            ...(cleanImageUrl ? { imageUrl: cleanImageUrl } : {}),
          },
        },
      };

      try {
        await messaging.send(message);
        successCount++;
        // Also persist to the user's in-app notifications subcollection so it always appears in Notification Center
        await firestore
          .collection("users")
          .doc(recipient.uid)
          .collection("notifications")
          .add({
            title: personalizedTitle,
            message: personalizedBody,
            type: actionType || "general",
            buttonText: buttonText || null,
            targetUrl: targetUrl || null,
            imageUrl: cleanImageUrl || null,
            bannerStyle: resolvedBannerStyle,
            timestamp: Date.now(),
            isRead: false,
          })
          .catch(() => {});
      } catch (err: any) {
        failureCount++;
        // If token is invalid or unregistered, clean it up
        if (
          err.code === "messaging/invalid-registration-token" ||
          err.code === "messaging/registration-token-not-registered"
        ) {
          await firestore.collection("users").doc(recipient.uid).update({
            fcmToken: admin.firestore.FieldValue.delete(),
          }).catch(() => {});
        }
      }
    });

    await Promise.allSettled(sendPromises);

    // Save dispatch record to Firestore 'notification_broadcasts' collection so it is visible in Firebase Console
    await firestore.collection("notification_broadcasts").add({
      title,
      body,
      buttonText: buttonText || null,
      targetUrl: targetUrl || null,
      imageUrl: cleanImageUrl || null,
      bannerStyle: resolvedBannerStyle,
      targetType,
      targetUserIds: recipients.map((r) => r.uid),
      actionType: actionType || "general",
      sentCount: successCount,
      failedCount: failureCount,
      totalRecipients: recipients.length,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
      createdMillis: Date.now(),
    }).catch((err) => {
      console.warn("Could not save to notification_broadcasts collection:", err?.message);
    });

    return NextResponse.json({
      success: true,
      sentCount: successCount,
      failedCount: failureCount,
      totalRecipients: recipients.length,
      message: `Successfully dispatched notifications to ${successCount} user(s).`,
    });
  } catch (error: any) {
    console.error("Failed to send push notifications:", error);
    return NextResponse.json(
      { success: false, error: error.message || "Internal server error" },
      { status: 500 }
    );
  }
}
