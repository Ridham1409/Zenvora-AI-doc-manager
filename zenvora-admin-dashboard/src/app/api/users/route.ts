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
}

export async function GET(req: NextRequest) {
  const authResult = await verifyAdminRequest(req);
  if (!authResult.authorized) {
    return errorResponse(authResult.error || "Unauthorized", authResult.status || 401);
  }

  try {
    const adminInit = getFirebaseAdmin();
    if (!adminInit.firestore) {
      return errorResponse("Firestore is not configured on Firebase Admin SDK.", 503);
    }

    const snapshot = await adminInit.firestore.collection("users").get();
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

    snapshot.forEach((doc) => {
      const data = doc.data();
      const lastActive = Number(data.lastActiveAt || data.updatedAt || 0);

      const userItem: UserTelemetryItem = {
        uid: doc.id,
        name: data.name || "Anonymous User",
        email: data.email || "",
        phoneNumber: data.phoneNumber || "",
        photoUrl: data.photoUrl || "",
        totalDocumentsCount: Number(data.totalDocumentsCount || 0),
        totalFoldersCount: Number(data.totalFoldersCount || 0),
        storageUsedBytes: Number(data.storageUsedBytes || 0),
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
      };

      users.push(userItem);

      totalDocs += userItem.totalDocumentsCount;
      totalFolders += userItem.totalFoldersCount;
      totalStorageBytes += userItem.storageUsedBytes;
      totalScans += userItem.scannedDocsCount;
      totalImports += userItem.importedDocsCount;
      totalPdfTools += userItem.pdfToolsUsedCount;
      totalOcr += userItem.ocrSuccessCount;
      totalAdImpressions += userItem.adImpressionsCount;
      totalZenAiQuestions += userItem.zenAiQuestionsCount;

      if (lastActive >= oneDayAgo) {
        active24h++;
      }
    });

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
      },
    });
  } catch (err: unknown) {
    const message = err instanceof Error ? err.message : "Failed to query users from Firestore";
    return errorResponse(message, 500);
  }
}
