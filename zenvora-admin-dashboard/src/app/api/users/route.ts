import "server-only";
import { NextRequest } from "next/server";
import { verifyAdminRequest } from "../../../lib/auth/admin-auth";
import { getFirebaseAdmin } from "../../../lib/firebase/admin";
import { successResponse, errorResponse } from "../../../lib/api/response";

export const dynamic = "force-dynamic";

export interface UserTelemetryItem {
  uid: string;
  name: string;
  email: string;
  phoneNumber?: string;
  photoUrl?: string;
  totalDocumentsCount: number;
  totalFoldersCount: number;
  storageUsedBytes: number;
  lastAddedDocumentTitle?: string;
  lastAddedDocumentCategory?: string;
  lastAddedDocumentAt?: number;
  lastOpenedAt?: number;
  totalActiveTimeSeconds?: number;
  dailyActiveTimeSeconds?: number;
  lastActiveDateStr?: string;
  scannedDocsCount: number;
  importedDocsCount: number;
  pdfToolsUsedCount: number;
  ocrSuccessCount: number;
  adImpressionsCount: number;
  zenAiQuestionsCount: number;
  vaultDocumentsCount: number;
  checklistsCount: number;
  completedChecklistsCount: number;
  recycleBinCount: number;
  appVersion: string;
  deviceModel: string;
  androidVersion: string;
  country: string;
  language: string;
  lastActiveAt: number;
  createdAt: number;
  isPremium: boolean;
  hasReviewedOnPlayStore: boolean;
  isDefaultPdfViewer?: boolean;
  hasNotificationPermission?: boolean;
  fcmToken?: string;
  previousPhoneNumbers?: string[];
  aiCreditsRemaining?: number;
  aiCreditsUsed?: number;
  adsDisabled?: boolean;
  totalReferralsCount?: number;
  referredByCode?: string;
  recentActivity?: Array<{ action: string; details: string; timestamp: number }>;
  birthDate?: string;
  isDeleted?: boolean;
  deletedAt?: number;
  isAppUninstalled?: boolean;
  isGuest?: boolean;
  authProvider?: string;
  activeRemindersCount?: number;
  activeReminders?: Array<{
    reminderId: string;
    documentId?: string;
    documentTitle: string;
    reminderType: string;
    expiryTimestamp: number;
    expiryDateFormatted: string;
    isPinnedToHome?: boolean;
    createdAt?: number;
  }>;
}

function parseFirestoreValue(field: any): any {
  if (!field) return undefined;
  if ("stringValue" in field) return field.stringValue;
  if ("integerValue" in field) return Number(field.integerValue);
  if ("doubleValue" in field) return Number(field.doubleValue);
  if ("booleanValue" in field) return field.booleanValue;
  if ("timestampValue" in field) return new Date(field.timestampValue).getTime();
  return undefined;
}

export async function GET(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status || 401);
  }

  try {
    const adminInit = getFirebaseAdmin();
    const users: UserTelemetryItem[] = [];

    let totalDocs = 0;
    let totalFolders = 0;
    let totalStorageBytes = 0;
    let totalScans = 0;
    let totalImports = 0;
    let totalPdfTools = 0;
    let totalOcr = 0;
    let totalAdImpressions = 0;
    let totalZenAiQuestions = 0;
    let active24h = 0;

    const oneDayAgo = Date.now() - 24 * 60 * 60 * 1000;

    if (adminInit.firestore) {
      // 1. Primary: Server-side Firebase Admin Firestore SDK
      const snapshot = await adminInit.firestore.collection("users").get();

      snapshot.forEach((doc) => {
        const data = doc.data();
        const lastActive = Number(data.lastActiveAt || data.updatedAt || 0);
        const createdAt = Number(data.createdAt || 0);
        const activeSec = Math.max(0, Number(data.totalActiveTimeSeconds || 0));
        const dailySec = Math.max(0, Number(data.dailyActiveTimeSeconds || 0));

        const userItem: UserTelemetryItem = {
          uid: doc.id,
          name: data.name || "Anonymous User",
          email: data.email || "",
          phoneNumber: data.phoneNumber || "",
          previousPhoneNumbers: Array.isArray(data.previousPhoneNumbers) ? data.previousPhoneNumbers : [],
          aiCreditsRemaining: typeof data.aiCreditsRemaining === "number" ? data.aiCreditsRemaining : 1,
          aiCreditsUsed: typeof data.aiCreditsUsed === "number" ? data.aiCreditsUsed : 0,
          adsDisabled: Boolean(data.adsDisabled || false),
          totalReferralsCount: Number(data.totalReferralsCount || 0),
          referredByCode: data.referredByCode || data.referredBy || "",
          recentActivity: Array.isArray(data.recentActivity) ? data.recentActivity.slice(-30) : [],
          photoUrl: data.photoUrl || "",
          totalDocumentsCount: Number(data.totalDocumentsCount || 0),
          totalFoldersCount: Number(data.totalFoldersCount || 0),
          storageUsedBytes: Number(data.storageUsedBytes || 0),
          lastAddedDocumentTitle: data.lastAddedDocumentTitle || undefined,
          lastAddedDocumentCategory: data.lastAddedDocumentCategory || undefined,
          lastAddedDocumentAt: data.lastAddedDocumentAt ? Number(data.lastAddedDocumentAt) : undefined,
          lastOpenedAt: data.lastOpenedAt ? Number(data.lastOpenedAt) : undefined,
          totalActiveTimeSeconds: activeSec,
          dailyActiveTimeSeconds: dailySec,
          lastActiveDateStr: data.lastActiveDateStr || undefined,
          scannedDocsCount: Number(data.scannedDocsCount || 0),
          importedDocsCount: Number(data.importedDocsCount || 0),
          pdfToolsUsedCount: Number(data.pdfToolsUsedCount || 0),
          ocrSuccessCount: Number(data.ocrSuccessCount || 0),
          adImpressionsCount: Number(data.adImpressionsCount || 0),
          zenAiQuestionsCount: Number(data.zenAiQuestionsCount || 0),
          vaultDocumentsCount: Number(data.vaultDocumentsCount || 0),
          checklistsCount: Number(data.checklistsCount || 0),
          completedChecklistsCount: Number(data.completedChecklistsCount || 0),
          recycleBinCount: Number(data.recycleBinCount || 0),
          appVersion: data.appVersion || "1.0.6",
          deviceModel: data.deviceModel || "Android Device",
          androidVersion: data.androidVersion || "Android",
          country: data.country || "IN",
          language: data.language || "en",
          lastActiveAt: lastActive,
          createdAt: Number(data.createdAt || 0),
          isPremium: Boolean(data.isPremium || false),
          hasReviewedOnPlayStore: Boolean(data.hasReviewedOnPlayStore || false),
          isDefaultPdfViewer: Boolean(data.isDefaultPdfViewer || false),
          hasNotificationPermission: Boolean(data.hasNotificationPermission !== undefined ? data.hasNotificationPermission : Boolean(data.fcmToken)),
          fcmToken: data.fcmToken || undefined,
          birthDate: data.birthDate || undefined,
          isDeleted: Boolean(data.isDeleted || false),
          deletedAt: data.deletedAt ? Number(data.deletedAt) : undefined,
          isAppUninstalled: Boolean(data.isAppUninstalled || false),
          isGuest: Boolean(data.isGuest || data.authProvider === "guest"),
          authProvider: data.authProvider || undefined,
          activeRemindersCount: Number(data.activeRemindersCount || (Array.isArray(data.activeReminders) ? data.activeReminders.length : 0)),
          activeReminders: Array.isArray(data.activeReminders) ? data.activeReminders : [],
        };

        users.push(userItem);
      });
    } else {
      // 2. Secondary: Firestore REST API using the authenticated admin's bearer token
      const token = req.headers.get("authorization")?.replace(/^bearer\s+/i, "")?.trim() || "";
      const projectId = process.env.FIREBASE_PROJECT_ID || process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID || "zenvora-ai-document-manager";
      const firestoreUrl = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/(default)/documents/users`;

      try {
        const restRes = await fetch(firestoreUrl, {
          headers: token ? { Authorization: `Bearer ${token}` } : {},
        });

        if (restRes.ok) {
          const restData = await restRes.json();
          const documents = restData.documents || [];

          for (const doc of documents) {
            const fields = doc.fields || {};
            const uid = doc.name ? doc.name.split("/").pop() : "user";
            const lastActive = Number(parseFirestoreValue(fields.lastActiveAt) || 0);
            const createdAt = Number(parseFirestoreValue(fields.createdAt) || 0);
            const activeSec = Math.max(0, Number(parseFirestoreValue(fields.totalActiveTimeSeconds) || 0));
            const dailySec = Math.max(0, Number(parseFirestoreValue(fields.dailyActiveTimeSeconds) || 0));

            const userItem: UserTelemetryItem = {
              uid,
              name: parseFirestoreValue(fields.name) || "Anonymous User",
              email: parseFirestoreValue(fields.email) || "",
              phoneNumber: parseFirestoreValue(fields.phoneNumber) || "",
              photoUrl: parseFirestoreValue(fields.photoUrl) || "",
              totalDocumentsCount: Number(parseFirestoreValue(fields.totalDocumentsCount) || 0),
              totalFoldersCount: Number(parseFirestoreValue(fields.totalFoldersCount) || 0),
              storageUsedBytes: Number(parseFirestoreValue(fields.storageUsedBytes) || 0),
              lastAddedDocumentTitle: parseFirestoreValue(fields.lastAddedDocumentTitle) || undefined,
              lastAddedDocumentCategory: parseFirestoreValue(fields.lastAddedDocumentCategory) || undefined,
              lastAddedDocumentAt: parseFirestoreValue(fields.lastAddedDocumentAt) ? Number(parseFirestoreValue(fields.lastAddedDocumentAt)) : undefined,
              lastOpenedAt: parseFirestoreValue(fields.lastOpenedAt) ? Number(parseFirestoreValue(fields.lastOpenedAt)) : undefined,
              totalActiveTimeSeconds: activeSec,
              dailyActiveTimeSeconds: dailySec,
              lastActiveDateStr: parseFirestoreValue(fields.lastActiveDateStr) || undefined,
              scannedDocsCount: Number(parseFirestoreValue(fields.scannedDocsCount) || 0),
              importedDocsCount: Number(parseFirestoreValue(fields.importedDocsCount) || 0),
              pdfToolsUsedCount: Number(parseFirestoreValue(fields.pdfToolsUsedCount) || 0),
              ocrSuccessCount: Number(parseFirestoreValue(fields.ocrSuccessCount) || 0),
              adImpressionsCount: Number(parseFirestoreValue(fields.adImpressionsCount) || 0),
              zenAiQuestionsCount: Number(parseFirestoreValue(fields.zenAiQuestionsCount) || 0),
              vaultDocumentsCount: Number(parseFirestoreValue(fields.vaultDocumentsCount) || 0),
              checklistsCount: Number(parseFirestoreValue(fields.checklistsCount) || 0),
              completedChecklistsCount: Number(parseFirestoreValue(fields.completedChecklistsCount) || 0),
              recycleBinCount: Number(parseFirestoreValue(fields.recycleBinCount) || 0),
              appVersion: parseFirestoreValue(fields.appVersion) || "1.0.6",
              deviceModel: parseFirestoreValue(fields.deviceModel) || "Android Device",
              androidVersion: parseFirestoreValue(fields.androidVersion) || "Android",
              country: parseFirestoreValue(fields.country) || "IN",
              language: parseFirestoreValue(fields.language) || "en",
              lastActiveAt: lastActive,
              createdAt: Number(parseFirestoreValue(fields.createdAt) || 0),
              isPremium: Boolean(parseFirestoreValue(fields.isPremium) || false),
              hasReviewedOnPlayStore: Boolean(parseFirestoreValue(fields.hasReviewedOnPlayStore) || false),
              isDefaultPdfViewer: Boolean(parseFirestoreValue(fields.isDefaultPdfViewer) || false),
              hasNotificationPermission: Boolean(parseFirestoreValue(fields.hasNotificationPermission) !== undefined ? parseFirestoreValue(fields.hasNotificationPermission) : Boolean(parseFirestoreValue(fields.fcmToken))),
              fcmToken: parseFirestoreValue(fields.fcmToken) || undefined,
              aiCreditsRemaining: typeof parseFirestoreValue(fields.aiCreditsRemaining) === "number" ? Number(parseFirestoreValue(fields.aiCreditsRemaining)) : 1,
              aiCreditsUsed: typeof parseFirestoreValue(fields.aiCreditsUsed) === "number" ? Number(parseFirestoreValue(fields.aiCreditsUsed)) : 0,
              adsDisabled: Boolean(parseFirestoreValue(fields.adsDisabled) || false),
              totalReferralsCount: Number(parseFirestoreValue(fields.totalReferralsCount) || 0),
              referredByCode: parseFirestoreValue(fields.referredByCode) || parseFirestoreValue(fields.referredBy) || "",
            };

            users.push(userItem);
          }
        }
      } catch (restErr) {
        console.warn("[api/users] Firestore REST query error:", restErr);
      }
    }

    let totalActiveSeconds = 0;
    let latestDocTitle: string | null = null;
    let latestDocUser: string | null = null;
    let latestDocTime: number = 0;

    // Aggregate summary metrics across all users
    for (const userItem of users) {
      totalDocs += userItem.totalDocumentsCount;
      totalFolders += userItem.totalFoldersCount;
      totalStorageBytes += userItem.storageUsedBytes;
      totalScans += userItem.scannedDocsCount;
      totalImports += userItem.importedDocsCount;
      totalPdfTools += userItem.pdfToolsUsedCount;
      totalOcr += userItem.ocrSuccessCount;
      totalAdImpressions += userItem.adImpressionsCount;
      totalZenAiQuestions += userItem.zenAiQuestionsCount;
      totalActiveSeconds += (userItem.totalActiveTimeSeconds || 0);

      if (userItem.lastAddedDocumentAt && userItem.lastAddedDocumentAt > latestDocTime) {
        latestDocTime = userItem.lastAddedDocumentAt;
        latestDocTitle = userItem.lastAddedDocumentTitle || "Untitled Document";
        latestDocUser = userItem.name;
      }

      if (userItem.lastActiveAt >= oneDayAgo) {
        active24h++;
      }
    }

    // Sort users by most recently active first
    users.sort((a, b) => b.lastActiveAt - a.lastActiveAt);

    return successResponse({
      users,
      summary: {
        totalUsers: users.length,
        totalDocuments: totalDocs,
        totalFolders,
        totalStorageBytes,
        totalScans,
        totalImports,
        totalPdfTools,
        totalOcr,
        totalAdImpressions,
        totalZenAiQuestions,
        activeToday: active24h,
        totalActiveSeconds,
        latestDocTitle,
        latestDocUser,
        latestDocTime,
      },
    });
  } catch (err: unknown) {
    const message = err instanceof Error ? err.message : "Failed to query users from Firestore";
    return errorResponse(message, 500);
  }
}

export async function PATCH(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status || 401);
  }

  try {
    const body = await req.json();
    const {
      uid,
      aiCreditsRemaining,
      adsDisabled,
      isPremium,
      subscriptionTier,
      subscriptionStatus,
      subscriptionExpiresAt,
      questNotificationClaimed,
      questDefaultPdfClaimed,
      questRateUsClaimed,
      questRateUsStatus,
    } = body;

    if (!uid) {
      return errorResponse("User UID is required", 400);
    }

    const adminInit = getFirebaseAdmin();
    const updates: Record<string, any> = { updatedAt: Date.now() };

    if (typeof aiCreditsRemaining === "number") {
      updates.aiCreditsRemaining = Math.max(0, aiCreditsRemaining);
    }
    if (typeof adsDisabled === "boolean") {
      updates.adsDisabled = adsDisabled;
    }
    if (typeof isPremium === "boolean") {
      updates.isPremium = isPremium;
      // If revoking premium, also default tier and status
      if (!isPremium && subscriptionTier === undefined) {
        updates.subscriptionTier = "free";
        updates.subscriptionStatus = "none";
        updates.subscriptionExpiresAt = 0;
      }
    }
    if (subscriptionTier !== undefined) {
      updates.subscriptionTier = subscriptionTier;
    }
    if (subscriptionStatus !== undefined) {
      updates.subscriptionStatus = subscriptionStatus;
    }
    if (subscriptionExpiresAt !== undefined) {
      updates.subscriptionExpiresAt = subscriptionExpiresAt;
    }
    if (typeof questNotificationClaimed === "boolean") {
      updates.questNotificationClaimed = questNotificationClaimed;
    }
    if (typeof questDefaultPdfClaimed === "boolean") {
      updates.questDefaultPdfClaimed = questDefaultPdfClaimed;
    }
    if (typeof questRateUsClaimed === "boolean") {
      updates.questRateUsClaimed = questRateUsClaimed;
    }
    if (questRateUsStatus !== undefined) {
      updates.questRateUsStatus = questRateUsStatus;
    }

    if (adminInit.firestore) {
      await adminInit.firestore.collection("users").doc(uid).set(updates, { merge: true });
      return successResponse({ uid, ...updates, message: "User settings updated successfully" });
    }

    return errorResponse("Firebase Admin Firestore unavailable", 500);
  } catch (err: unknown) {
    const message = err instanceof Error ? err.message : "Failed to update user";
    return errorResponse(message, 500);
  }
}


export async function DELETE(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status || 401);
  }

  try {
    const url = new URL(req.url);
    let uid = url.searchParams.get("uid");
    if (!uid) {
      const body = await req.json().catch(() => ({}));
      uid = body.uid;
    }

    if (!uid) {
      return errorResponse("User UID is required for deletion", 400);
    }

    const adminInit = getFirebaseAdmin();

    // 1. Delete from Firestore
    if (adminInit.firestore) {
      await adminInit.firestore.collection("users").doc(uid).delete();
    }

    // 2. Delete from Firebase Auth if available
    if (adminInit.auth) {
      try {
        await adminInit.auth.deleteUser(uid);
      } catch (authErr: any) {
        console.warn("[api/users] Failed to delete user from Auth:", authErr.message);
      }
    }

    return successResponse({ uid, message: `User ${uid} successfully deleted from database and auth.` });
  } catch (err: unknown) {
    const message = err instanceof Error ? err.message : "Failed to delete user";
    return errorResponse(message, 500);
  }
}