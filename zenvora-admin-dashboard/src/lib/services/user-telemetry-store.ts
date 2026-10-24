import { getClientFirestore } from "../firebase/client";
import { collection, getDocs } from "firebase/firestore";

export interface UserTelemetryItem {
  uid: string;
  name: string;
  email: string;
  phoneNumber?: string;
  previousPhoneNumbers?: string[];
  aiCreditsRemaining?: number;
  aiCreditsUsed?: number;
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
  adsDisabled?: boolean;
  totalReferralsCount?: number;
  referredByCode?: string;
  recentActivity?: Array<{ action: string; details: string; timestamp: number }>;
}

export interface UsersSummary {
  totalUsers: number;
  totalDocuments: number;
  totalFolders: number;
  totalStorageBytes: number;
  totalScans: number;
  totalImports: number;
  totalPdfTools: number;
  totalOcr: number;
  totalAdImpressions: number;
  totalZenAiQuestions?: number;
  activeToday: number;
  totalActiveSeconds?: number;
  latestDocTitle?: string | null;
  latestDocUser?: string | null;
  latestDocTime?: number;
}

// In-memory module cache to prevent reset to 0 across page transitions
let cachedUsers: UserTelemetryItem[] = [];
let cachedSummary: UsersSummary | null = null;
let isFetching = false;
const listeners = new Set<(users: UserTelemetryItem[], summary: UsersSummary | null) => void>();

export function getCachedUsers() {
  if (cachedUsers.length === 0 && typeof window !== "undefined") {
    try {
      const stored = sessionStorage.getItem("zenvora_users_cache");
      const storedSum = sessionStorage.getItem("zenvora_summary_cache");
      if (stored) cachedUsers = JSON.parse(stored);
      if (storedSum) cachedSummary = JSON.parse(storedSum);
    } catch (_) {}
  }
  return { users: cachedUsers, summary: cachedSummary };
}

export function subscribeUserTelemetry(cb: (users: UserTelemetryItem[], summary: UsersSummary | null) => void) {
  listeners.add(cb);
  return () => {
    listeners.delete(cb);
  };
}

function notifyListeners() {
  listeners.forEach((cb) => cb(cachedUsers, cachedSummary));
  if (typeof window !== "undefined") {
    try {
      sessionStorage.setItem("zenvora_users_cache", JSON.stringify(cachedUsers));
      sessionStorage.setItem("zenvora_summary_cache", JSON.stringify(cachedSummary));
    } catch (_) {}
  }
}

export async function loadUserTelemetry(getIdToken?: () => Promise<string | null>, forceRefresh = false) {
  if (isFetching && !forceRefresh) return { users: cachedUsers, summary: cachedSummary };
  isFetching = true;

  try {
    let loadedUsers: UserTelemetryItem[] = [];

    // 1. Direct Firestore client (Most reliable & fastest in browser)
    try {
      const db = getClientFirestore();
      const querySnapshot = await getDocs(collection(db, "users"));
      querySnapshot.forEach((doc) => {
        const d = doc.data();
        const lastActive = Number(d.lastActiveAt || d.updatedAt || 0);
        const createdAt = Number(d.createdAt || 0);
        const activeSec = Math.max(0, Number(d.totalActiveTimeSeconds || 0));
        const dailySec = Math.max(0, Number(d.dailyActiveTimeSeconds || 0));

        loadedUsers.push({
          uid: doc.id,
          name: d.name || "Anonymous User",
          email: d.email || "",
          phoneNumber: d.phoneNumber || "",
          previousPhoneNumbers: Array.isArray(d.previousPhoneNumbers) ? d.previousPhoneNumbers : [],
          aiCreditsRemaining: typeof d.aiCreditsRemaining === "number" ? d.aiCreditsRemaining : 1,
          aiCreditsUsed: typeof d.aiCreditsUsed === "number" ? d.aiCreditsUsed : 0,
          photoUrl: d.photoUrl || "",
          totalDocumentsCount: Number(d.totalDocumentsCount || 0),
          totalFoldersCount: Number(d.totalFoldersCount || 0),
          storageUsedBytes: Number(d.storageUsedBytes || 0),
          lastAddedDocumentTitle: d.lastAddedDocumentTitle || undefined,
          lastAddedDocumentCategory: d.lastAddedDocumentCategory || undefined,
          lastAddedDocumentAt: d.lastAddedDocumentAt ? Number(d.lastAddedDocumentAt) : undefined,
          lastOpenedAt: d.lastOpenedAt ? Number(d.lastOpenedAt) : undefined,
          totalActiveTimeSeconds: activeSec,
          dailyActiveTimeSeconds: dailySec,
          lastActiveDateStr: d.lastActiveDateStr || undefined,
          scannedDocsCount: Number(d.scannedDocsCount || 0),
          importedDocsCount: Number(d.importedDocsCount || 0),
          pdfToolsUsedCount: Number(d.pdfToolsUsedCount || 0),
          ocrSuccessCount: Number(d.ocrSuccessCount || 0),
          adImpressionsCount: Number(d.adImpressionsCount || 0),
          zenAiQuestionsCount: Number(d.zenAiQuestionsCount || 0),
          vaultDocumentsCount: Number(d.vaultDocumentsCount || 0),
          checklistsCount: Number(d.checklistsCount || 0),
          completedChecklistsCount: Number(d.completedChecklistsCount || 0),
          recycleBinCount: Number(d.recycleBinCount || 0),
          appVersion: d.appVersion || "1.0.6",
          deviceModel: d.deviceModel || "Android Device",
          androidVersion: d.androidVersion || "Android",
          country: d.country || "IN",
          language: d.language || "en",
          lastActiveAt: lastActive,
          createdAt: Number(d.createdAt || 0),
          isPremium: Boolean(d.isPremium || false),
          hasReviewedOnPlayStore: Boolean(d.hasReviewedOnPlayStore || false),
          isDefaultPdfViewer: Boolean(d.isDefaultPdfViewer || false),
          hasNotificationPermission: Boolean(d.hasNotificationPermission !== undefined ? d.hasNotificationPermission : Boolean(d.fcmToken)),
          fcmToken: d.fcmToken || undefined,
          adsDisabled: Boolean(d.adsDisabled || false),
          totalReferralsCount: Number(d.totalReferralsCount || 0),
          referredByCode: d.referredByCode || d.referredBy || "",
          recentActivity: Array.isArray(d.recentActivity) ? d.recentActivity.slice(-30) : [],
        });
      });
    } catch (clientErr) {
      console.warn("Client Firestore fetch error, falling back to API:", clientErr);
    }

    // 2. Server API fallback if client returned nothing
    if (loadedUsers.length === 0 && getIdToken) {
      try {
        const token = await getIdToken();
        const res = await fetch("/api/users", {
          headers: token ? { Authorization: `Bearer ${token}` } : {},
        });
        const data = await res.json();
        if (res.ok && data.success && Array.isArray(data.data?.users) && data.data.users.length > 0) {
          loadedUsers = data.data.users;
        }
      } catch (apiErr) {
        console.warn("Server API fetch error:", apiErr);
      }
    }

    // Only update cache if we have records or if it was an intentional refresh
    if (loadedUsers.length > 0 || cachedUsers.length === 0) {
      loadedUsers.sort((a, b) => b.lastActiveAt - a.lastActiveAt);

      let totalDocs = 0;
      let totalFolders = 0;
      let totalStorageBytes = 0;
      let totalScans = 0;
      let totalImports = 0;
      let totalPdfTools = 0;
      let totalOcr = 0;
      let totalAdImpressions = 0;
      let totalZenAiQuestions = 0;
      let activeToday = 0;
      let totalActiveSeconds = 0;
      let latestDocTitle: string | null = null;
      let latestDocUser: string | null = null;
      let latestDocTime = 0;

      const oneDayAgo = Date.now() - 24 * 60 * 60 * 1000;

      loadedUsers.forEach((u) => {
        totalDocs += u.totalDocumentsCount;
        totalFolders += u.totalFoldersCount;
        totalStorageBytes += u.storageUsedBytes;
        totalScans += u.scannedDocsCount;
        totalImports += u.importedDocsCount;
        totalPdfTools += u.pdfToolsUsedCount;
        totalOcr += u.ocrSuccessCount;
        totalAdImpressions += u.adImpressionsCount;
        totalZenAiQuestions += u.zenAiQuestionsCount;
        totalActiveSeconds += u.totalActiveTimeSeconds || 0;

        if (u.lastAddedDocumentAt && u.lastAddedDocumentAt > latestDocTime) {
          latestDocTime = u.lastAddedDocumentAt;
          latestDocTitle = u.lastAddedDocumentTitle || "Untitled Document";
          latestDocUser = u.name;
        }

        if (u.lastActiveAt >= oneDayAgo) {
          activeToday++;
        }
      });

      cachedUsers = loadedUsers;
      cachedSummary = {
        totalUsers: loadedUsers.length,
        totalDocuments: totalDocs,
        totalFolders,
        totalStorageBytes,
        totalScans,
        totalImports,
        totalPdfTools,
        totalOcr,
        totalAdImpressions,
        totalZenAiQuestions,
        activeToday,
        totalActiveSeconds,
        latestDocTitle,
        latestDocUser,
        latestDocTime,
      };

      notifyListeners();
    }
  } finally {
    isFetching = false;
  }

  return { users: cachedUsers, summary: cachedSummary };
}

export async function updateUserRemoteControls(
  uid: string,
  updates: { aiCreditsRemaining?: number; adsDisabled?: boolean; isPremium?: boolean }
) {
  try {
    const db = getClientFirestore();
    const { doc, setDoc } = await import("firebase/firestore");
    await setDoc(doc(db, "users", uid), { ...updates, updatedAt: Date.now() }, { merge: true });
  } catch (clientErr) {
    console.warn("Client Firestore update failed, trying server API:", clientErr);
    try {
      await fetch("/api/users", {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ uid, ...updates }),
      });
    } catch (apiErr) {
      console.error("API update error:", apiErr);
    }
  }

  // Update in-memory cache
  cachedUsers = cachedUsers.map((u) => {
    if (u.uid === uid) {
      return {
        ...u,
        ...(typeof updates.aiCreditsRemaining === "number" ? { aiCreditsRemaining: updates.aiCreditsRemaining } : {}),
        ...(typeof updates.adsDisabled === "boolean" ? { adsDisabled: updates.adsDisabled } : {}),
        ...(typeof updates.isPremium === "boolean" ? { isPremium: updates.isPremium } : {}),
      };
    }
    return u;
  });

  notifyListeners();
  return true;
}
