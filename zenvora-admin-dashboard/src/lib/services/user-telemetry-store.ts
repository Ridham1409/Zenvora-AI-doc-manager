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
  // Quest Funnel & Step Intelligence
  questNotificationClaimed?: boolean;
  questDefaultPdfClaimed?: boolean;
  questRateUsClaimed?: boolean;
  questRateUsStatus?: "NOT_STARTED" | "PENDING_REVIEW" | "CLAIMABLE" | "CLAIMED";
  questRateUsSubmittedAt?: number;
  questCompletedCount?: number;
  currentQuestStep?: "STEP_1_NOTIFICATION" | "STEP_2_DEFAULT_PDF" | "STEP_3_RATE_US" | "STEP_4_REFERRAL" | "COMPLETED";
  // Subscription Intelligence
  subscriptionTier?: "free" | "pro_monthly" | "pro_yearly" | "pro_lifetime" | string;
  subscriptionStatus?: "none" | "active" | "expiring_soon" | "expired";
  subscriptionExpiresAt?: number;
  subscriptionStartedAt?: number;
  // Birth Date & Account Lifecycle Intelligence
  birthDate?: string;
  isDeleted?: boolean;
  deletedAt?: number;
  isGuest?: boolean;
  authProvider?: string;
  isAppUninstalled?: boolean;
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
  // Funnel analytics
  stuckStep1Count: number;
  stuckStep2Count: number;
  stuckStep3Count: number;
  pendingReviewCount: number;
  completedAllQuestsCount: number;
  // Subscription analytics
  totalSubscribers: number;
  activeSubscribers: number;
  expiringSubscribers: number;
  expiredSubscribers: number;
  // Expiry Reminders & Partner Monetization
  totalActiveReminders: number;
  remindersExpiringWeek: number;
  remindersExpired: number;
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
  if (isFetching && !forceRefresh) {
    return { users: cachedUsers, summary: cachedSummary };
  }

  isFetching = true;
  let loadedUsers: UserTelemetryItem[] = [];

  try {
    // 1. Try Client SDK direct read
    try {
      const db = getClientFirestore();
      const snap = await getDocs(collection(db, "users"));
      snap.forEach((doc) => {
        const d = doc.data();
        const lastActive = Number(d.lastActiveAt || d.updatedAt || d.createdAt || 0);
        const name = d.displayName || d.customDisplayName || d.name || "Zenvora User";
        const email = d.email || "No email";
        const phone = d.phoneNumber || "";
        const photo = d.photoUrl || d.photoURL || "";

        let prevPhones: string[] = [];
        if (Array.isArray(d.previousPhoneNumbers)) {
          prevPhones = d.previousPhoneNumbers;
        }

        const notifClaimed = Boolean(d.questNotificationClaimed || false);
        const pdfClaimed = Boolean(d.questDefaultPdfClaimed || false);
        const rateClaimed = Boolean(d.questRateUsClaimed || false);
        const rateStatus = (d.questRateUsStatus as any) || (rateClaimed ? "CLAIMED" : "NOT_STARTED");
        const rateSubmittedAt = Number(d.questRateUsSubmittedAt || 0);

        let completedCount = 0;
        if (notifClaimed) completedCount++;
        if (pdfClaimed) completedCount++;
        if (rateClaimed) completedCount++;
        const refCount = Number(d.totalReferralsCount || 0);
        if (refCount > 0) completedCount++;

        const hasNotif = Boolean(d.hasNotificationPermission !== undefined ? d.hasNotificationPermission : Boolean(d.fcmToken));
        const isDefPdf = Boolean(d.isDefaultPdfViewer || false);

        let currentStep: "STEP_1_NOTIFICATION" | "STEP_2_DEFAULT_PDF" | "STEP_3_RATE_US" | "STEP_4_REFERRAL" | "COMPLETED" = "COMPLETED";
        if (!hasNotif && !notifClaimed) {
          currentStep = "STEP_1_NOTIFICATION";
        } else if (!isDefPdf && !pdfClaimed) {
          currentStep = "STEP_2_DEFAULT_PDF";
        } else if (!rateClaimed) {
          currentStep = "STEP_3_RATE_US";
        } else if (refCount === 0) {
          currentStep = "STEP_4_REFERRAL";
        }

        loadedUsers.push({
          uid: doc.id,
          name,
          email,
          phoneNumber: phone,
          previousPhoneNumbers: prevPhones,
          aiCreditsRemaining: Number(d.aiCreditsRemaining !== undefined ? d.aiCreditsRemaining : 1),
          aiCreditsUsed: Number(d.aiCreditsUsed || 0),
          photoUrl: photo,
          totalDocumentsCount: Number(d.totalDocumentsCount || 0),
          totalFoldersCount: Number(d.totalFoldersCount || 0),
          storageUsedBytes: Number(d.storageUsedBytes || 0),
          lastAddedDocumentTitle: d.lastAddedDocumentTitle || undefined,
          lastAddedDocumentCategory: d.lastAddedDocumentCategory || undefined,
          lastAddedDocumentAt: d.lastAddedDocumentAt ? Number(d.lastAddedDocumentAt) : undefined,
          lastOpenedAt: d.lastOpenedAt ? Number(d.lastOpenedAt) : undefined,
          totalActiveTimeSeconds: Number(d.totalActiveTimeSeconds || 0),
          dailyActiveTimeSeconds: Number(d.dailyActiveTimeSeconds || 0),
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
          appVersion: d.appVersion || "1.0.7",
          deviceModel: d.deviceModel || "Android Device",
          androidVersion: d.androidVersion || "Android",
          country: d.country || "IN",
          language: d.language || "en",
          lastActiveAt: lastActive,
          createdAt: Number(d.createdAt || 0),
          isPremium: Boolean(d.isPremium || false),
          hasReviewedOnPlayStore: Boolean(d.hasReviewedOnPlayStore || false),
          isDefaultPdfViewer: isDefPdf,
          hasNotificationPermission: hasNotif,
          fcmToken: d.fcmToken || undefined,
          adsDisabled: Boolean(d.adsDisabled || false),
          totalReferralsCount: refCount,
          referredByCode: d.referredByCode || d.referredBy || "",
          recentActivity: Array.isArray(d.recentActivity) ? d.recentActivity.slice(-30) : [],
          questNotificationClaimed: notifClaimed,
          questDefaultPdfClaimed: pdfClaimed,
          questRateUsClaimed: rateClaimed,
          questRateUsStatus: rateStatus,
          questRateUsSubmittedAt: rateSubmittedAt,
          questCompletedCount: completedCount,
          currentQuestStep: (d.currentQuestStep as any) || currentStep,
          subscriptionTier: d.subscriptionTier || (d.isPremium ? "pro_monthly" : "free"),
          subscriptionStatus: d.subscriptionStatus || (d.isPremium ? "active" : "none"),
          subscriptionExpiresAt: d.subscriptionExpiresAt ? Number(d.subscriptionExpiresAt) : undefined,
          subscriptionStartedAt: d.subscriptionStartedAt ? Number(d.subscriptionStartedAt) : undefined,
          birthDate: d.birthDate || undefined,
          isDeleted: Boolean(d.isDeleted || false),
          deletedAt: d.deletedAt ? Number(d.deletedAt) : undefined,
          isAppUninstalled: Boolean(d.isAppUninstalled || false),
          activeRemindersCount: Number(d.activeRemindersCount || (Array.isArray(d.activeReminders) ? d.activeReminders.length : 0)),
          activeReminders: Array.isArray(d.activeReminders) ? d.activeReminders : [],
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

      let stuckStep1Count = 0;
      let stuckStep2Count = 0;
      let stuckStep3Count = 0;
      let pendingReviewCount = 0;
      let completedAllQuestsCount = 0;
      let totalSubscribers = 0;
      let activeSubscribers = 0;
      let expiringSubscribers = 0;
      let expiredSubscribers = 0;

      let totalActiveReminders = 0;
      let remindersExpiringWeek = 0;
      let remindersExpired = 0;

      const oneDayAgo = Date.now() - 24 * 60 * 60 * 1000;
      const now = Date.now();
      const sevenDaysAhead = now + 7 * 24 * 3600 * 1000;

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

        // Funnel checks
        if (!u.hasNotificationPermission && !u.questNotificationClaimed) {
          stuckStep1Count++;
        }
        if (!u.isDefaultPdfViewer && !u.questDefaultPdfClaimed) {
          stuckStep2Count++;
        }
        if (!u.questRateUsClaimed) {
          stuckStep3Count++;
        }
        if (u.questRateUsStatus === "PENDING_REVIEW") {
          pendingReviewCount++;
        }
        if ((u.questCompletedCount || 0) >= 4) {
          completedAllQuestsCount++;
        }

        // Subscription metrics
        const subTier = u.subscriptionTier || (u.isPremium ? "pro_monthly" : "free");
        const subExpiresAt = u.subscriptionExpiresAt || 0;
        const isPro = subTier !== "free";
        if (isPro) {
          totalSubscribers++;
          if (subTier === "pro_lifetime") {
            activeSubscribers++;
          } else if (subExpiresAt > Date.now()) {
            activeSubscribers++;
            if (subExpiresAt - Date.now() <= 7 * 24 * 3600 * 1000) {
              expiringSubscribers++;
            }
          } else if (subExpiresAt > 0) {
            expiredSubscribers++;
          }
        }

        // Expiry reminders telemetry
        if (Array.isArray(u.activeReminders)) {
          totalActiveReminders += u.activeReminders.length;
          u.activeReminders.forEach((r) => {
            const expTs = Number(r.expiryTimestamp || 0);
            if (expTs > 0) {
              if (expTs < now) {
                remindersExpired++;
              } else if (expTs <= sevenDaysAhead) {
                remindersExpiringWeek++;
              }
            }
          });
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
        stuckStep1Count,
        stuckStep2Count,
        stuckStep3Count,
        pendingReviewCount,
        completedAllQuestsCount,
        totalSubscribers,
        activeSubscribers,
        expiringSubscribers,
        expiredSubscribers,
        totalActiveReminders,
        remindersExpiringWeek,
        remindersExpired,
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
  updates: {
    aiCreditsRemaining?: number;
    adsDisabled?: boolean;
    isPremium?: boolean;
    questRateUsClaimed?: boolean;
    questRateUsStatus?: "NOT_STARTED" | "PENDING_REVIEW" | "CLAIMABLE" | "CLAIMED";
  }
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
        ...(typeof updates.questRateUsClaimed === "boolean" ? { questRateUsClaimed: updates.questRateUsClaimed } : {}),
        ...(updates.questRateUsStatus ? { questRateUsStatus: updates.questRateUsStatus } : {}),
      };
    }
    return u;
  });

  notifyListeners();
  return true;
}

/**
 * Computes human-readable remaining subscription duration for admin display.
 */
export function getSubscriptionTimeRemaining(expiresAt?: number, tier?: string): {
  text: string;
  isExpiringSoon: boolean;
  isExpired: boolean;
  colorClass: string;
} {
  if (!tier || tier === "free") {
    return { text: "Free Plan", isExpiringSoon: false, isExpired: false, colorClass: "text-slate-400" };
  }
  if (tier === "pro_lifetime") {
    return { text: "Lifetime Pro ♾️", isExpiringSoon: false, isExpired: false, colorClass: "text-amber-400 font-bold" };
  }
  if (!expiresAt || expiresAt === 0) {
    return { text: "Active (No Expiry)", isExpiringSoon: false, isExpired: false, colorClass: "text-emerald-400" };
  }

  const now = Date.now();
  const diffMs = expiresAt - now;

  if (diffMs <= 0) {
    const daysAgo = Math.floor(Math.abs(diffMs) / (24 * 3600 * 1000));
    return {
      text: daysAgo === 0 ? "Expired today" : `Expired ${daysAgo}d ago`,
      isExpiringSoon: false,
      isExpired: true,
      colorClass: "text-rose-400 font-semibold",
    };
  }

  const days = Math.floor(diffMs / (24 * 3600 * 1000));
  if (days < 7) {
    return {
      text: `Expires in ${days} ${days === 1 ? "day" : "days"} ⚠️`,
      isExpiringSoon: true,
      isExpired: false,
      colorClass: "text-amber-400 font-bold",
    };
  }
  if (days < 30) {
    return {
      text: `Expires in ${days} days`,
      isExpiringSoon: days < 14,
      isExpired: false,
      colorClass: days < 14 ? "text-amber-300" : "text-emerald-400",
    };
  }
  const months = Math.floor(days / 30);
  const remDays = days % 30;
  return {
    text: `Expires in ${months}m ${remDays > 0 ? remDays + "d" : ""}`,
    isExpiringSoon: false,
    isExpired: false,
    colorClass: "text-emerald-400",
  };
}

/**
 * Grants or modifies a user subscription remotely from the admin dashboard.
 */
export async function updateUserSubscription(
  userId: string,
  tier: "free" | "pro_monthly" | "pro_yearly" | "pro_lifetime",
  durationMonths: number = 1,
  getIdToken?: () => Promise<string | null>
): Promise<{ success: boolean; error?: string }> {
  try {
    const expiresAt =
      tier === "pro_lifetime"
        ? 0
        : tier === "free"
        ? 0
        : Date.now() + durationMonths * 30 * 24 * 60 * 60 * 1000;
    const status = tier === "free" ? "none" : "active";
    const isPremium = tier !== "free";

    const payload = {
      uid: userId,
      subscriptionTier: tier,
      subscriptionStatus: status,
      subscriptionExpiresAt: expiresAt,
      subscriptionStartedAt: Date.now(),
      isPremium,
    };

    // 1. Try client Firestore
    try {
      const db = getClientFirestore();
      const { doc, setDoc } = await import("firebase/firestore");
      await setDoc(doc(db, "users", userId), payload, { merge: true });
    } catch (clientErr) {
      console.warn("Client Firestore update subscription failed:", clientErr);
    }

    // 2. Also call server PATCH API to guarantee write with admin credentials
    try {
      const token = getIdToken ? await getIdToken() : null;
      await fetch("/api/users", {
        method: "PATCH",
        headers: {
          "Content-Type": "application/json",
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: JSON.stringify(payload),
      });
    } catch (apiErr) {
      console.warn("Server API update subscription failed:", apiErr);
    }

    // Update in-memory cache
    cachedUsers = cachedUsers.map((u) => {
      if (u.uid === userId) {
        return {
          ...u,
          subscriptionTier: tier,
          subscriptionStatus: status,
          subscriptionExpiresAt: expiresAt,
          isPremium,
        };
      }
      return u;
    });
    notifyListeners();

    return { success: true };
  } catch (err: any) {
    return { success: false, error: err.message || "Failed to update subscription." };
  }
}

/**
 * Deletes a user permanently from the database and removes them from cache.
 */
export async function deleteUserFromDatabase(
  userId: string,
  getIdToken?: () => Promise<string | null>
): Promise<{ success: boolean; error?: string }> {
  try {
    // 1. Delete from Firestore client SDK if available
    try {
      const db = getClientFirestore();
      const { doc, deleteDoc } = await import("firebase/firestore");
      await deleteDoc(doc(db, "users", userId));
    } catch (clientErr) {
      console.warn("Client Firestore delete failed, falling back to server API:", clientErr);
    }

    // 2. Call server DELETE API to clean up Firebase Auth & Firestore Admin
    if (getIdToken) {
      try {
        const token = await getIdToken();
        const res = await fetch(`/api/users?uid=${encodeURIComponent(userId)}`, {
          method: "DELETE",
          headers: token ? { Authorization: `Bearer ${token}` } : {},
        });
        if (!res.ok) {
          const errData = await res.json().catch(() => ({}));
          console.warn("Server DELETE API returned error:", errData);
        }
      } catch (apiErr) {
        console.warn("Server DELETE API call failed:", apiErr);
      }
    }

    // 3. Remove user from local in-memory cache and notify subscribers
    cachedUsers = cachedUsers.filter((u) => u.uid !== userId);
    notifyListeners();

    return { success: true };
  } catch (err: any) {
    return { success: false, error: err.message || "Failed to delete user." };
  }
}

export interface OpenRouterStatus {
  activeKeyIndex: number;
  activeKeyRedacted: string;
  totalKeys: number;
  exhaustedCount: number;
  exhaustedIndices: number[];
  status: "operational" | "warning" | "critical";
  lastUpdated: number;
  lastFailoverReason?: string;
}

export async function fetchOpenRouterStatus(): Promise<OpenRouterStatus> {
  try {
    const db = getClientFirestore();
    const { doc, getDoc } = await import("firebase/firestore");
    const snap = await getDoc(doc(db, "system_status", "openrouter"));
    if (snap.exists()) {
      const data = snap.data();
      return {
        activeKeyIndex: data.activeKeyIndex ?? 0,
        activeKeyRedacted: data.activeKeyRedacted ?? "sk-or-v1-998...c344",
        totalKeys: data.totalKeys ?? 4,
        exhaustedCount: data.exhaustedCount ?? 0,
        exhaustedIndices: data.exhaustedIndices ?? [],
        status: data.status ?? "operational",
        lastUpdated: data.lastUpdated ?? Date.now(),
        lastFailoverReason: data.lastFailoverReason,
      };
    }
  } catch (err) {
    console.warn("Failed to fetch OpenRouter status from Firestore:", err);
  }
  return {
    activeKeyIndex: 0,
    activeKeyRedacted: "sk-or-v1-998...c344",
    totalKeys: 4,
    exhaustedCount: 0,
    exhaustedIndices: [],
    status: "operational",
    lastUpdated: Date.now(),
  };
}

export async function resetOpenRouterKeyPool(): Promise<{ success: boolean; error?: string }> {
  try {
    const db = getClientFirestore();
    const { doc, setDoc } = await import("firebase/firestore");
    await setDoc(
      doc(db, "system_status", "openrouter"),
      {
        activeKeyIndex: 0,
        activeKeyRedacted: "sk-or-v1-998...c344",
        totalKeys: 4,
        exhaustedCount: 0,
        exhaustedIndices: [],
        status: "operational",
        lastUpdated: Date.now(),
        lastFailoverReason: "Reset from Admin Dashboard",
      },
      { merge: true }
    );
    return { success: true };
  } catch (err: any) {
    return { success: false, error: err.message || "Failed to reset key pool" };
  }
}
