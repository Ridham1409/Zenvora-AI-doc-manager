"use client";

import React, { useEffect, useState } from "react";
import {
  X,
  Mail,
  Phone,
  Smartphone,
  Calendar,
  Clock,
  HardDrive,
  Folder,
  FileText,
  Camera,
  Download,
  Cpu,
  ShieldCheck,
  Lock,
  CheckSquare,
  Trash2,
  Sparkles,
  Star,
  Hourglass,
  Layers,
  Bell,
  BellOff,
  Activity,
  CheckCircle,
  AlertTriangle,
  Send,
  ExternalLink,
  Gift,
  Check,
  Crown,
} from "lucide-react";
import { UserTelemetryItem, updateUserRemoteControls, updateUserSubscription, getSubscriptionTimeRemaining, deleteUserFromDatabase } from "../../lib/services/user-telemetry-store";
import { isBirthdayToday, calculateAge } from "../../lib/utils/birthday";
import { useAuth } from "../../lib/auth/auth-context";
import { Badge } from "../ui/Badge";
import { Button } from "../ui/Button";

interface UserDetailsModalProps {
  user: UserTelemetryItem | null;
  isOpen: boolean;
  onClose: () => void;
  onUserUpdated?: () => void;
}

function formatBytes(bytes: number): string {
  if (bytes === 0) return "0 B";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + " " + sizes[i];
}

function formatExactDate(timestamp?: number): string {
  if (!timestamp || timestamp <= 0) return "--";
  return new Date(timestamp).toLocaleString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
  });
}

function formatDuration(seconds?: number): string {
  const sec = seconds || 0;
  if (sec <= 0) return "< 1 min";
  if (sec < 60) return `${sec}s`;
  const m = Math.floor(sec / 60);
  const remainingSec = sec % 60;
  if (m < 60) {
    return remainingSec > 0 ? `${m}m ${remainingSec}s` : `${m}m`;
  }
  const h = Math.floor(m / 60);
  const remainingM = m % 60;
  if (h < 24) {
    return remainingM > 0 ? `${h}h ${remainingM}m` : `${h}h`;
  }
  const d = Math.floor(h / 24);
  const remainingH = h % 24;
  return remainingH > 0 ? `${d}d ${remainingH}h` : `${d}d`;
}

export function UserDetailsModal({ user, isOpen, onClose, onUserUpdated }: UserDetailsModalProps) {
  const { getIdToken } = useAuth();
  const [isUpdating, setIsUpdating] = useState(false);
  const [isDeletingUser, setIsDeletingUser] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);
  const [credits, setCredits] = useState(user?.aiCreditsRemaining ?? 1);
  const [adsDisabled, setAdsDisabled] = useState(Boolean(user?.adsDisabled));
  const [customCreditsInput, setCustomCreditsInput] = useState("");
  const [statusMessage, setStatusMessage] = useState<string | null>(null);

  // 1-on-1 Push Notification state
  const [notifTitle, setNotifTitle] = useState("");
  const [notifBody, setNotifBody] = useState("");
  const [notifButton, setNotifButton] = useState("");
  const [notifUrl, setNotifUrl] = useState("");
  const [isSendingNotif, setIsSendingNotif] = useState(false);
  const [notifSuccess, setNotifSuccess] = useState<string | null>(null);

  // Active Expiry Reminders state (synced from Android app v12+)
  const [reminders, setReminders] = useState<
    Array<{
      id: string;
      documentId: string;
      documentTitle: string;
      reminderType: string;
      expiryTimestamp: number;
      expiryDateFormatted?: string;
      scheduledMessages?: Array<{
        daysBefore: number;
        scheduledAt: number;
        scheduledDateStr: string;
        title: string;
        body: string;
        status: "scheduled" | "sent" | "skipped_past";
      }>;
    }>
  >([]);
  const [expandedReminderId, setExpandedReminderId] = useState<string | null>(null);
  const [isLoadingReminders, setIsLoadingReminders] = useState(false);

  // Synced User Checklists state
  const [checklists, setChecklists] = useState<
    Array<{
      id: string;
      title: string;
      purpose: string;
      totalItems: number;
      readyCount: number;
      missingItems: string[];
      isPinnedToHome: boolean;
      createdAt?: number;
      updatedAt?: number;
    }>
  >([]);
  const [isLoadingChecklists, setIsLoadingChecklists] = useState(false);

  useEffect(() => {
    if (user && isOpen) {
      setCredits(user.aiCreditsRemaining ?? 1);
      setAdsDisabled(Boolean(user.adsDisabled));
      setStatusMessage(null);
      setNotifSuccess(null);

      // Fetch synced document expiry reminders & checklists
      setIsLoadingReminders(true);
      setIsLoadingChecklists(true);
      getIdToken()
        .then((token) => {
          const headers: Record<string, string> = token ? { Authorization: `Bearer ${token}` } : {};
          return Promise.all([
            fetch(`/api/users/reminders?uid=${encodeURIComponent(user.uid)}`, { headers })
              .then((res) => res.json())
              .then((data) => {
                if (data.success && Array.isArray(data.data?.reminders)) {
                  setReminders(data.data.reminders);
                } else {
                  setReminders([]);
                }
              })
              .catch(() => setReminders([]))
              .finally(() => setIsLoadingReminders(false)),
            fetch(`/api/users/checklists?uid=${encodeURIComponent(user.uid)}`, { headers })
              .then((res) => res.json())
              .then((data) => {
                if (data.success && Array.isArray(data.data?.checklists)) {
                  setChecklists(data.data.checklists);
                } else {
                  setChecklists([]);
                }
              })
              .catch(() => setChecklists([]))
              .finally(() => setIsLoadingChecklists(false)),
          ]);
        });
    }
  }, [user, isOpen]);

  const handleDeleteUser = async () => {
    if (!user) return;
    setIsDeletingUser(true);
    try {
      const res = await deleteUserFromDatabase(user.uid, getIdToken);
      if (res.success) {
        setStatusMessage("User successfully deleted.");
        onUserUpdated?.();
        setTimeout(() => {
          setShowDeleteConfirm(false);
          onClose();
        }, 800);
      } else {
        setStatusMessage("Error deleting user: " + (res.error || "Failed"));
      }
    } finally {
      setIsDeletingUser(false);
    }
  };

  const handleUpdateCredits = async (newAmount: number) => {
    if (!user) return;
    setIsUpdating(true);
    try {
      await updateUserRemoteControls(user.uid, { aiCreditsRemaining: newAmount });
      setCredits(newAmount);
      setStatusMessage(`✅ AI credits updated to ${newAmount}`);
      setTimeout(() => setStatusMessage(null), 3500);
      onUserUpdated?.();
    } finally {
      setIsUpdating(false);
    }
  };

  const handleUpdateSubscription = async (
    tier: "free" | "pro_monthly" | "pro_yearly" | "pro_lifetime",
    months: number = 1
  ) => {
    if (!user) return;
    setIsUpdating(true);
    try {
      const res = await updateUserSubscription(user.uid, tier, months, getIdToken);
      if (res.success) {
        setStatusMessage(
          tier === "free"
            ? "✅ Reverted user to Free tier (Pro revoked)."
            : `👑 Granted ${tier.replace("_", " ").toUpperCase()} subscription!`
        );
        setTimeout(() => setStatusMessage(null), 4000);
        onUserUpdated?.();
      } else {
        setStatusMessage(`❌ ${res.error}`);
      }
    } finally {
      setIsUpdating(false);
    }
  };

  const handleToggleAds = async () => {
    if (!user) return;
    setIsUpdating(true);
    const nextVal = !adsDisabled;
    try {
      await updateUserRemoteControls(user.uid, { adsDisabled: nextVal });
      setAdsDisabled(nextVal);
      setStatusMessage(nextVal ? "🚫 Ads completely disabled for this user" : "✅ Ads enabled for this user");
      setTimeout(() => setStatusMessage(null), 3500);
      onUserUpdated?.();
    } finally {
      setIsUpdating(false);
    }
  };

  const handleApproveReview = async () => {
    if (!user) return;
    setIsUpdating(true);
    try {
      const newCredits = (user.aiCreditsRemaining || 0) + 3;
      await updateUserRemoteControls(user.uid, {
        questRateUsClaimed: true,
        questRateUsStatus: "CLAIMED",
        aiCreditsRemaining: newCredits,
      });
      setCredits(newCredits);
      setStatusMessage("⭐ Review verified! +3 AI Credits granted to user.");
      setTimeout(() => setStatusMessage(null), 4000);
      onUserUpdated?.();
    } finally {
      setIsUpdating(false);
    }
  };

  const handleSendDirectNotification = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user || !notifTitle || !notifBody) return;
    setIsSendingNotif(true);
    setNotifSuccess(null);
    try {
      const token = await getIdToken();
      const res = await fetch("/api/notifications/send", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: JSON.stringify({
          targetType: "specific",
          targetUserIds: [user.uid],
          title: notifTitle,
          body: notifBody,
          buttonText: notifButton || undefined,
          targetUrl: notifUrl || undefined,
          useUserNameTemplate: true,
        }),
      });
      const data = await res.json();
      if (res.ok && data.success) {
        setNotifSuccess("🚀 Push notification sent directly to " + user.name);
        setNotifTitle("");
        setNotifBody("");
        setNotifButton("");
        setNotifUrl("");
        setTimeout(() => setNotifSuccess(null), 4000);
      } else {
        alert("Failed to send: " + (data.error || "Unknown error"));
      }
    } catch (err: any) {
      alert("Network error: " + err.message);
    } finally {
      setIsSendingNotif(false);
    }
  };

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    if (isOpen) {
      window.addEventListener("keydown", handleKeyDown);
    }
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [isOpen, onClose]);

  if (!isOpen || !user) return null;

  const isReviewPending = user.questRateUsStatus === "PENDING_REVIEW";

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 sm:p-6 overflow-y-auto">
      {/* Backdrop */}
      <div
        className="fixed inset-0 bg-black/80 backdrop-blur-md transition-opacity"
        onClick={onClose}
      />

      {/* Modal Dialog */}
      <div className="relative w-full max-w-2xl bg-slate-950 border border-slate-800 rounded-2xl shadow-2xl overflow-hidden z-10 my-8">
        {/* Header */}
        <div className="relative bg-gradient-to-r from-indigo-950/70 via-slate-900 to-slate-950 border-b border-slate-800 p-6">
          <button
            onClick={onClose}
            className="absolute top-5 right-5 p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>

          <div className="flex items-start gap-4">
            {user.photoUrl ? (
              <img
                src={user.photoUrl}
                alt={user.name}
                className="w-16 h-16 rounded-2xl object-cover border-2 border-slate-700 shadow-md shrink-0"
              />
            ) : (
              <div className="w-16 h-16 rounded-2xl bg-gradient-to-br from-indigo-600 to-violet-700 text-white font-bold text-2xl flex items-center justify-center shadow-lg shrink-0">
                {(user.name.charAt(0) || "U").toUpperCase()}
              </div>
            )}

            <div className="space-y-1">
              <div className="flex items-center gap-2 flex-wrap">
                <h2 className="text-lg font-bold text-white tracking-tight">{user.name}</h2>
                {user.questRateUsClaimed && (
                  <Badge variant="connected" dot={false}>
                    <span className="flex items-center gap-1">
                      <Star className="w-3 h-3 fill-amber-400 text-amber-400" />
                      Reviewed (+3)
                    </span>
                  </Badge>
                )}
                {isReviewPending && (
                  <Badge variant="warning" dot={true}>
                    Review Pending
                  </Badge>
                )}
                {user.isPremium && (
                  <Badge variant="warning">Premium</Badge>
                )}
              </div>

              <div className="text-xs text-slate-300 flex items-center gap-2">
                <Mail className="w-3.5 h-3.5 text-slate-500" />
                <span>{user.email || "No Email Provided"}</span>
              </div>

              {user.phoneNumber ? (
                <div className="text-xs text-cyan-400 font-mono flex items-center gap-2">
                  <Phone className="w-3.5 h-3.5 text-cyan-500" />
                  <span>{user.phoneNumber}</span>
                </div>
              ) : (
                <div className="text-xs text-slate-500 italic flex items-center gap-2">
                  <Phone className="w-3.5 h-3.5 text-slate-600" />
                  <span>No Phone Number</span>
                </div>
              )}

              {/* Date of Birth & Age Indicator */}
              <div className="text-xs flex items-center gap-2 flex-wrap pt-0.5">
                {user.birthDate ? (
                  <div className="flex items-center gap-1.5">
                    <span className="text-pink-400 font-medium flex items-center gap-1">
                      🎂 {user.birthDate}
                      {calculateAge(user.birthDate) !== null && (
                        <span className="text-slate-400 font-normal">({calculateAge(user.birthDate)} years old)</span>
                      )}
                    </span>
                    {isBirthdayToday(user.birthDate) && (
                      <span className="px-2 py-0.5 rounded-full text-[10px] font-extrabold bg-pink-500/20 text-pink-300 border border-pink-500/40 animate-pulse shadow-sm shadow-pink-900/50">
                        🎉 Birthday Today!
                      </span>
                    )}
                  </div>
                ) : (
                  <span className="text-slate-500 italic">🎂 No birth date recorded</span>
                )}
              </div>

              {/* Account Status Badge */}
              <div className="flex items-center gap-2 pt-0.5">
                {user.isDeleted ? (
                  <span className="px-2 py-0.5 rounded bg-rose-950/80 text-rose-300 border border-rose-800 text-[11px] font-semibold flex items-center gap-1">
                    🛑 Account Deleted by User {user.deletedAt ? `(${formatExactDate(user.deletedAt)})` : ""}
                  </span>
                ) : (user.isAppUninstalled || (user.lastActiveAt && (Date.now() - user.lastActiveAt > 14 * 86400000))) ? (
                  <span className="px-2 py-0.5 rounded bg-amber-950/80 text-amber-300 border border-amber-800 text-[11px] font-semibold flex items-center gap-1">
                    ⚠️ Inactive / App Uninstalled (&gt;14 days)
                  </span>
                ) : (
                  <span className="px-2 py-0.5 rounded bg-emerald-950/80 text-emerald-300 border border-emerald-800 text-[11px] font-semibold flex items-center gap-1">
                    🟢 Active Account
                  </span>
                )}
              </div>

              {user.previousPhoneNumbers && user.previousPhoneNumbers.length > 0 && (
                <div className="text-[11px] text-slate-400 mt-1 flex flex-wrap items-center gap-1.5">
                  <span className="text-slate-500 font-medium">Previous:</span>
                  {user.previousPhoneNumbers.map((num, i) => (
                    <span key={i} className="px-1.5 py-0.5 rounded bg-slate-800/80 text-cyan-300 font-mono text-[10px] border border-slate-700/50">
                      {num}
                    </span>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>

        {/* Content Body */}
        <div className="p-6 space-y-6 max-h-[75vh] overflow-y-auto">
          {/* Section: AI Credits Quest Progress Funnel */}
          <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-4 space-y-3">
            <div className="flex items-center justify-between">
              <h3 className="text-xs font-bold text-white uppercase tracking-wider flex items-center gap-2">
                <Gift className="w-4 h-4 text-pink-400" />
                Free AI Credits Quest Progress ({user.questCompletedCount || 0}/4 Steps Done)
              </h3>
              <span className="text-xs font-mono font-semibold text-pink-400">
                {user.currentQuestStep || "IN_PROGRESS"}
              </span>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 text-xs">
              {/* Step 1: Notifications */}
              <div className={`p-2.5 rounded-lg border flex flex-col justify-between ${
                user.questNotificationClaimed
                  ? "bg-emerald-950/30 border-emerald-800/50 text-emerald-300"
                  : user.hasNotificationPermission
                  ? "bg-blue-950/30 border-blue-800/50 text-blue-300"
                  : "bg-slate-950/60 border-slate-800 text-slate-400"
              }`}>
                <div className="flex items-center justify-between">
                  <span className="font-semibold flex items-center gap-1">
                    <Bell className="w-3.5 h-3.5" /> 1. Notif
                  </span>
                  {user.questNotificationClaimed ? <Check className="w-3 h-3 text-emerald-400" /> : <span className="text-[10px] font-mono">+1</span>}
                </div>
                <span className="text-[10px] mt-1 font-mono">
                  {user.questNotificationClaimed ? "Claimed (+1)" : user.hasNotificationPermission ? "Allowed" : "Stuck ❌"}
                </span>
              </div>

              {/* Step 2: Default PDF */}
              <div className={`p-2.5 rounded-lg border flex flex-col justify-between ${
                user.questDefaultPdfClaimed
                  ? "bg-emerald-950/30 border-emerald-800/50 text-emerald-300"
                  : user.isDefaultPdfViewer
                  ? "bg-amber-950/30 border-amber-800/50 text-amber-300"
                  : "bg-slate-950/60 border-slate-800 text-slate-400"
              }`}>
                <div className="flex items-center justify-between">
                  <span className="font-semibold flex items-center gap-1">
                    <FileText className="w-3.5 h-3.5" /> 2. Def PDF
                  </span>
                  {user.questDefaultPdfClaimed ? <Check className="w-3 h-3 text-emerald-400" /> : <span className="text-[10px] font-mono">+2</span>}
                </div>
                <span className="text-[10px] mt-1 font-mono">
                  {user.questDefaultPdfClaimed ? "Claimed (+2)" : user.isDefaultPdfViewer ? "Default Active" : "Stuck ❌"}
                </span>
              </div>

              {/* Step 3: Rate Us */}
              <div className={`p-2.5 rounded-lg border flex flex-col justify-between ${
                user.questRateUsClaimed
                  ? "bg-emerald-950/30 border-emerald-800/50 text-emerald-300"
                  : isReviewPending
                  ? "bg-amber-950/40 border-amber-500/60 text-amber-300 animate-pulse"
                  : "bg-slate-950/60 border-slate-800 text-slate-400"
              }`}>
                <div className="flex items-center justify-between">
                  <span className="font-semibold flex items-center gap-1">
                    <Star className="w-3.5 h-3.5" /> 3. Rate Us
                  </span>
                  {user.questRateUsClaimed ? <Check className="w-3 h-3 text-emerald-400" /> : <span className="text-[10px] font-mono">+3</span>}
                </div>
                <span className="text-[10px] mt-1 font-mono">
                  {user.questRateUsClaimed ? "Claimed (+3)" : isReviewPending ? "In Review ⏳" : "Not Rated ❌"}
                </span>
              </div>

              {/* Step 4: Referral */}
              <div className={`p-2.5 rounded-lg border flex flex-col justify-between ${
                (user.totalReferralsCount || 0) > 0
                  ? "bg-emerald-950/30 border-emerald-800/50 text-emerald-300"
                  : "bg-slate-950/60 border-slate-800 text-slate-400"
              }`}>
                <div className="flex items-center justify-between">
                  <span className="font-semibold flex items-center gap-1">
                    <Sparkles className="w-3.5 h-3.5" /> 4. Referral
                  </span>
                  <span className="text-[10px] font-mono">+{((user.totalReferralsCount || 0) * 5)}</span>
                </div>
                <span className="text-[10px] mt-1 font-mono">
                  {(user.totalReferralsCount || 0) > 0 ? `${user.totalReferralsCount} Friends Joined` : "0 Referred"}
                </span>
              </div>
            </div>

            {/* Special Review Verification Alert & 1-Click Approve */}
            {isReviewPending && (
              <div className="mt-2 p-3 rounded-lg bg-amber-950/50 border border-amber-500/50 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="text-xs">
                  <div className="font-semibold text-amber-300 flex items-center gap-1.5">
                    <Clock className="w-4 h-4 text-amber-400" />
                    Review Pending Verification (Submitted {formatExactDate(user.questRateUsSubmittedAt)})
                  </div>
                  <div className="text-[11px] text-slate-300 mt-0.5">
                    User submitted a review on Google Play Store. Verify and unlock +3 AI Credits now.
                  </div>
                </div>
                <button
                  disabled={isUpdating}
                  onClick={handleApproveReview}
                  className="px-3 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-500 text-white font-semibold text-xs transition-colors shrink-0 flex items-center gap-1.5 shadow"
                >
                  <Star className="w-3.5 h-3.5 fill-white" />
                  Approve Review & Grant +3
                </button>
              </div>
            )}
          </div>

          {/* Section: Subscription & Pro Plan Management */}
          {user && (() => {
            const subInfo = getSubscriptionTimeRemaining(user.subscriptionExpiresAt, user.subscriptionTier);
            return (
              <div className="bg-gradient-to-r from-purple-950/40 via-indigo-950/30 to-slate-900/60 border border-purple-500/30 rounded-xl p-4 space-y-3">
                <div className="flex items-center justify-between flex-wrap gap-2">
                  <h3 className="text-xs font-bold text-purple-300 uppercase tracking-wider flex items-center gap-2">
                    <Crown className="w-4 h-4 text-purple-400" />
                    Subscription & Pro Expiry Management
                  </h3>
                  <span className={`text-xs font-bold ${subInfo.colorClass}`}>
                    {subInfo.text}
                  </span>
                </div>

                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 text-xs">
                  <div className="p-2.5 rounded-lg bg-slate-950/60 border border-slate-800">
                    <div className="text-[10px] text-slate-400">Current Tier</div>
                    <div className="font-bold text-white capitalize mt-0.5">
                      {user.subscriptionTier ? user.subscriptionTier.replace("_", " ") : (user.isPremium ? "Pro Monthly" : "Free Plan")}
                    </div>
                  </div>
                  <div className="p-2.5 rounded-lg bg-slate-950/60 border border-slate-800">
                    <div className="text-[10px] text-slate-400">Status</div>
                    <div className="font-bold text-white capitalize mt-0.5">
                      {user.subscriptionStatus || (user.isPremium ? "Active" : "None")}
                    </div>
                  </div>
                  <div className="p-2.5 rounded-lg bg-slate-950/60 border border-slate-800">
                    <div className="text-[10px] text-slate-400">Expiration Date</div>
                    <div className="font-semibold text-slate-200 mt-0.5">
                      {user.subscriptionTier === "pro_lifetime" ? "Never (Lifetime)" : formatExactDate(user.subscriptionExpiresAt)}
                    </div>
                  </div>
                  <div className="p-2.5 rounded-lg bg-slate-950/60 border border-slate-800">
                    <div className="text-[10px] text-slate-400">Remaining Time</div>
                    <div className={`font-bold mt-0.5 ${subInfo.colorClass}`}>
                      {subInfo.text}
                    </div>
                  </div>
                </div>

                {/* 1-Click Subscription Tier Adjusters */}
                <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-purple-900/40">
                  <span className="text-[11px] text-slate-400 mr-1">Remote Actions:</span>
                  <button
                    type="button"
                    disabled={isUpdating}
                    onClick={() => handleUpdateSubscription("pro_monthly", 1)}
                    className="px-2.5 py-1 rounded-lg bg-purple-900/60 hover:bg-purple-800 text-purple-200 border border-purple-600/50 text-xs font-semibold transition-colors flex items-center gap-1 shadow-sm"
                  >
                    <Crown className="w-3 h-3 text-purple-400" />
                    +1 Month Pro
                  </button>
                  <button
                    type="button"
                    disabled={isUpdating}
                    onClick={() => handleUpdateSubscription("pro_yearly", 12)}
                    className="px-2.5 py-1 rounded-lg bg-purple-900/60 hover:bg-purple-800 text-purple-200 border border-purple-600/50 text-xs font-semibold transition-colors flex items-center gap-1 shadow-sm"
                  >
                    <Crown className="w-3 h-3 text-purple-400" />
                    +1 Year Pro
                  </button>
                  <button
                    type="button"
                    disabled={isUpdating}
                    onClick={() => handleUpdateSubscription("pro_lifetime")}
                    className="px-2.5 py-1 rounded-lg bg-amber-900/60 hover:bg-amber-800 text-amber-200 border border-amber-600/50 text-xs font-semibold transition-colors flex items-center gap-1 shadow-sm"
                  >
                    <Crown className="w-3 h-3 text-amber-400" />
                    Lifetime Pro ♾️
                  </button>
                  {(user.isPremium || (user.subscriptionTier && user.subscriptionTier !== "free") || user.subscriptionStatus === "active") ? (
                    <button
                      type="button"
                      disabled={isUpdating}
                      onClick={() => handleUpdateSubscription("free")}
                      className="px-3 py-1.5 rounded-lg bg-rose-950/80 hover:bg-rose-900 text-rose-300 border border-rose-700/60 text-xs font-bold transition-all flex items-center gap-1.5 shadow-sm"
                    >
                      <X className="w-3.5 h-3.5 text-rose-400" />
                      Revoke Pro Immediately
                    </button>
                  ) : (
                    <span className="text-[11px] text-slate-500 italic self-center">
                      (Currently Free Plan)
                    </span>
                  )}
                </div>
              </div>
            );
          })()}

          {/* Section: Remote Controls (Ads Toggle & AI Credits) */}
          <div className="bg-gradient-to-r from-violet-950/40 via-indigo-950/30 to-slate-900/60 border border-violet-500/30 rounded-xl p-4 space-y-4">
            <div className="flex items-center justify-between flex-wrap gap-2">
              <h3 className="text-xs font-bold text-violet-300 uppercase tracking-wider flex items-center gap-2">
                <Sparkles className="w-4 h-4 text-violet-400" />
                Admin Remote Control & Feature Toggles
              </h3>
              <div className="flex items-center gap-2">
                {statusMessage && (
                  <span className="text-[11px] font-semibold text-emerald-400 bg-emerald-950/80 px-2 py-0.5 rounded border border-emerald-800">
                    {statusMessage}
                  </span>
                )}
                <Badge variant={adsDisabled ? "warning" : "connected"}>
                  {adsDisabled ? "Ads Disabled (VIP)" : "Ads Active"}
                </Badge>
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              {/* Remote Ad Suppression */}
              <div className="bg-slate-950/80 border border-slate-800 rounded-lg p-3 space-y-2">
                <div className="text-xs font-semibold text-slate-300 flex items-center justify-between">
                  <span>In-App Advertisements</span>
                  <span className={adsDisabled ? "text-amber-400 font-mono text-[11px]" : "text-emerald-400 font-mono text-[11px]"}>
                    {adsDisabled ? "Disabled (Ad-Free VIP)" : "Enabled (Normal)"}
                  </span>
                </div>
                <p className="text-[11px] text-slate-400 leading-relaxed">
                  {adsDisabled
                    ? "All ads are remotely blocked across this user's app in real-time."
                    : "User experiences standard banners, interstitials, and app open ads."}
                </p>
                <button
                  disabled={isUpdating}
                  onClick={handleToggleAds}
                  className={`w-full py-1.5 px-3 rounded text-xs font-semibold transition-colors flex items-center justify-center gap-2 ${
                    adsDisabled
                      ? "bg-emerald-600 hover:bg-emerald-500 text-white"
                      : "bg-red-600 hover:bg-red-500 text-white"
                  }`}
                >
                  {adsDisabled ? <Bell className="w-3.5 h-3.5" /> : <BellOff className="w-3.5 h-3.5" />}
                  {adsDisabled ? "Re-Enable In-App Ads" : "Disable All Ads for User"}
                </button>
              </div>

              {/* Adjust AI Credits */}
              <div className="bg-slate-950/80 border border-slate-800 rounded-lg p-3 space-y-2">
                <div className="text-xs font-semibold text-slate-300 flex items-center justify-between">
                  <span>Zen AI Credits Balance</span>
                  <span className="text-violet-400 font-mono font-bold text-sm">{credits} Credits</span>
                </div>
                <div className="flex items-center gap-1.5 flex-wrap">
                  {[1, 5, 10, 20].map((num) => (
                    <button
                      key={num}
                      disabled={isUpdating}
                      onClick={() => handleUpdateCredits(credits + num)}
                      className="px-2.5 py-1 rounded bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-mono font-medium"
                    >
                      +{num}
                    </button>
                  ))}
                  <button
                    disabled={isUpdating || credits <= 0}
                    onClick={() => handleUpdateCredits(Math.max(0, credits - 1))}
                    className="px-2.5 py-1 rounded bg-slate-800 hover:bg-slate-700 text-red-300 text-xs font-mono font-medium"
                  >
                    -1
                  </button>
                </div>
                <div className="flex items-center gap-2 pt-1">
                  <input
                    type="number"
                    placeholder="Set custom"
                    value={customCreditsInput}
                    onChange={(e) => setCustomCreditsInput(e.target.value)}
                    className="w-24 px-2 py-1 rounded bg-slate-900 border border-slate-700 text-xs text-white font-mono focus:outline-none focus:border-violet-500"
                  />
                  <button
                    disabled={isUpdating || !customCreditsInput}
                    onClick={() => {
                      const num = parseInt(customCreditsInput, 10);
                      if (!isNaN(num)) {
                        handleUpdateCredits(Math.max(0, num));
                        setCustomCreditsInput("");
                      }
                    }}
                    className="px-3 py-1 rounded bg-violet-600 hover:bg-violet-500 text-white text-xs font-semibold disabled:opacity-50"
                  >
                    Set Credits
                  </button>
                </div>
              </div>
            </div>
          </div>

          {/* Section: Direct 1-on-1 Push Notification */}
          <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-4 space-y-3">
            <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider flex items-center justify-between">
              <span className="flex items-center gap-2">
                <Send className="w-4 h-4 text-cyan-400" />
                Send Direct Push Notification to {user.name}
              </span>
              {notifSuccess && <span className="text-[11px] text-emerald-400 font-semibold">{notifSuccess}</span>}
            </h3>

            <form onSubmit={handleSendDirectNotification} className="space-y-3 text-xs">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-[11px] text-slate-400">Title</label>
                  <input
                    type="text"
                    required
                    placeholder="e.g. Special AI Credits Refill!"
                    value={notifTitle}
                    onChange={(e) => setNotifTitle(e.target.value)}
                    className="w-full mt-1 px-3 py-1.5 rounded-lg bg-slate-950 border border-slate-800 text-white placeholder-slate-600 focus:outline-none focus:border-cyan-500"
                  />
                </div>
                <div>
                  <label className="text-[11px] text-slate-400">Action Button Text (Optional)</label>
                  <input
                    type="text"
                    placeholder="e.g. Claim +3 Credits"
                    value={notifButton}
                    onChange={(e) => setNotifButton(e.target.value)}
                    className="w-full mt-1 px-3 py-1.5 rounded-lg bg-slate-950 border border-slate-800 text-white placeholder-slate-600 focus:outline-none focus:border-cyan-500"
                  />
                </div>
              </div>

              <div>
                <label className="text-[11px] text-slate-400">Message Body</label>
                <textarea
                  rows={2}
                  required
                  placeholder="e.g. Hey {{name}}, we added 5 Free AI Queries to your Zenvora account!"
                  value={notifBody}
                  onChange={(e) => setNotifBody(e.target.value)}
                  className="w-full mt-1 px-3 py-1.5 rounded-lg bg-slate-950 border border-slate-800 text-white placeholder-slate-600 focus:outline-none focus:border-cyan-500 resize-none"
                />
              </div>

              <div className="flex items-center justify-between gap-3 pt-1">
                <span className="text-[10px] text-slate-500">
                  Works even when the phone is locked or app is closed via high-priority FCM.
                </span>
                <button
                  type="submit"
                  disabled={isSendingNotif || !notifTitle || !notifBody}
                  className="px-4 py-1.5 rounded-lg bg-cyan-600 hover:bg-cyan-500 text-white font-semibold text-xs flex items-center gap-1.5 disabled:opacity-50 transition-colors"
                >
                  <Send className="w-3.5 h-3.5" />
                  {isSendingNotif ? "Sending..." : "Send to User"}
                </button>
              </div>
            </form>
          </div>

          {/* Section: Active User Document Checklists */}
          <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-4 space-y-3">
            <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider flex items-center justify-between">
              <span className="flex items-center gap-2">
                <CheckSquare className="w-4 h-4 text-cyan-400" />
                User Checklists & Pending Goals ({checklists.length})
              </span>
              {isLoadingChecklists && <span className="text-[11px] text-slate-500">Syncing...</span>}
            </h3>

            {checklists.length === 0 && !isLoadingChecklists ? (
              <div className="text-xs text-slate-500 py-2">
                No checklists synced for this user yet.
              </div>
            ) : (
              <div className="space-y-2 max-h-56 overflow-y-auto pr-1">
                {checklists.map((chk) => {
                  const isDone = chk.totalItems > 0 && chk.readyCount >= chk.totalItems;
                  return (
                    <div
                      key={chk.id}
                      className="rounded-lg bg-slate-950/80 border border-slate-800/80 p-3 text-xs space-y-2"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <div className="min-w-0">
                          <div className="font-semibold text-white truncate">{chk.title}</div>
                          <div className="text-[11px] text-slate-400">
                            {chk.readyCount} of {chk.totalItems} docs ready
                            {chk.createdAt ? ` • Created ${formatExactDate(chk.createdAt)}` : ""}
                          </div>
                        </div>
                        <div className="flex items-center gap-2 shrink-0">
                          <span
                            className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${
                              isDone
                                ? "bg-emerald-950/70 text-emerald-300 border-emerald-800"
                                : "bg-amber-950/70 text-amber-300 border-amber-800"
                            }`}
                          >
                            {isDone ? "Completed" : `${chk.missingItems.length} Pending`}
                          </span>
                          {!isDone && (
                            <button
                              type="button"
                              onClick={() => {
                                setNotifTitle(`Complete Your ${chk.title} Docs`);
                                setNotifBody(
                                  `Hey {{name}}, add your remaining ${chk.missingItems.length} document(s) in Zenvora so your ${chk.title} checklist is 100% ready!`
                                );
                                setNotifButton("Open Checklists");
                                setNotifUrl("zenvora://checklists");
                                setStatusMessage(`Prefilled reminder for "${chk.title}" above — hit Send to User!`);
                              }}
                              className="px-2 py-1 rounded bg-cyan-950 hover:bg-cyan-900 text-cyan-300 border border-cyan-800/70 text-[10px] font-semibold"
                            >
                              Nudge User
                            </button>
                          )}
                        </div>
                      </div>
                      {chk.missingItems.length > 0 && (
                        <div className="flex flex-wrap gap-1 pt-0.5">
                          {chk.missingItems.slice(0, 6).map((m, idx) => (
                            <span
                              key={idx}
                              className="px-1.5 py-0.5 rounded bg-slate-900 text-slate-300 border border-slate-800 text-[10px]"
                            >
                              Missing: {m}
                            </span>
                          ))}
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </div>

          {/* Section: Active Document Expiry Reminders */}
          <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-4 space-y-3">
            <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider flex items-center justify-between">
              <span className="flex items-center gap-2">
                <Calendar className="w-4 h-4 text-amber-400" />
                Active Document Expiry Reminders ({reminders.length})
              </span>
              {isLoadingReminders && <span className="text-[11px] text-slate-500">Syncing...</span>}
            </h3>

            {reminders.length === 0 && !isLoadingReminders ? (
              <div className="text-xs text-slate-500 py-2">
                No active document expiry reminders scheduled yet (or user is on v11 or earlier).
              </div>
            ) : (
              <div className="space-y-2 max-h-52 overflow-y-auto pr-1">
                {reminders.map((rem) => {
                  const daysLeft = Math.ceil((rem.expiryTimestamp - Date.now()) / (24 * 60 * 60 * 1000));
                  const dateLabel =
                    rem.expiryDateFormatted ||
                    new Date(rem.expiryTimestamp).toLocaleDateString("en-IN", {
                      day: "numeric",
                      month: "short",
                      year: "numeric",
                    });
                  const badgeStyle =
                    daysLeft <= 0
                      ? "bg-red-950/70 text-red-300 border-red-800"
                      : daysLeft <= 7
                      ? "bg-amber-950/70 text-amber-300 border-amber-800"
                      : "bg-emerald-950/70 text-emerald-300 border-emerald-800";

                    const isExpanded = expandedReminderId === rem.id;
                  const scheduledList = rem.scheduledMessages || [];
                  const upcomingCount = scheduledList.filter((m) => m.status === "scheduled").length;

                  return (
                    <div
                      key={rem.id}
                      className="rounded-lg bg-slate-950/80 border border-slate-800/80 text-xs overflow-hidden"
                    >
                      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 p-2.5">
                        <div className="min-w-0">
                          <div className="font-semibold text-white truncate flex items-center gap-2">
                            <span>{rem.documentTitle}</span>
                            <span className="text-[10px] px-1.5 py-0.5 rounded bg-slate-800 text-cyan-300 font-mono">
                              {rem.reminderType.replace(/_/g, " ")}
                            </span>
                          </div>
                          <div className="text-[11px] text-slate-400 mt-0.5 flex flex-wrap items-center gap-2">
                            <span>
                              Expires on: <strong className="text-slate-200">{dateLabel}</strong>
                            </span>
                            {scheduledList.length > 0 && (
                              <button
                                type="button"
                                onClick={() => setExpandedReminderId(isExpanded ? null : rem.id)}
                                className="text-[10px] text-cyan-400 hover:text-cyan-300 underline font-medium"
                              >
                                {isExpanded
                                  ? "Hide schedule"
                                  : `View ${scheduledList.length} scheduled messages (${upcomingCount} pending)`}
                              </button>
                            )}
                          </div>
                        </div>

                        <div className="flex items-center gap-2 shrink-0">
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${badgeStyle}`}>
                            {daysLeft <= 0 ? "Expired" : `${daysLeft}d left`}
                          </span>
                          <button
                            type="button"
                            onClick={() => {
                              setNotifTitle(`⚠️ Expiry Alert: ${rem.documentTitle}`);
                              setNotifBody(
                                `Hey ${user.name.split(" ")[0] || "there"}, your ${rem.reminderType.replace(/_/g, " ")} expires on ${dateLabel}. Tap to check or renew on time!`
                              );
                              setNotifButton("📄 View Document");
                              setNotifUrl(rem.documentId ? `zenvora://document/${rem.documentId}` : "zenvora://reminders");
                            }}
                            className="px-2 py-1 rounded-md bg-cyan-950/60 hover:bg-cyan-900/70 border border-cyan-800/60 text-cyan-300 text-[10px] font-semibold transition-colors"
                          >
                            ⚡ Nudge
                          </button>
                        </div>
                      </div>

                      {isExpanded && scheduledList.length > 0 && (
                        <div className="border-t border-slate-800/80 bg-slate-900/60 px-3 py-2 space-y-1.5">
                          <div className="text-[10px] uppercase tracking-wider font-semibold text-slate-400">
                            Scheduled Auto-Messages Timeline
                          </div>
                          {scheduledList.map((cp) => (
                            <div
                              key={cp.daysBefore}
                              className="flex flex-col sm:flex-row sm:items-center justify-between gap-1 py-1 border-b border-slate-800/40 last:border-b-0 text-[11px]"
                            >
                              <div className="min-w-0">
                                <span className="font-mono text-cyan-300 mr-1.5">
                                  {cp.daysBefore === 0 ? "[Expiry Day]" : `[${cp.daysBefore}d before]`}
                                </span>
                                <span className="text-slate-200 font-medium">{cp.title}</span>
                                <div className="text-[10px] text-slate-400 truncate">{cp.body}</div>
                              </div>
                              <div className="flex items-center gap-2 shrink-0">
                                <span className="text-[10px] text-slate-300 font-mono">{cp.scheduledDateStr}</span>
                                <span
                                  className={`px-1.5 py-0.5 rounded text-[9px] font-bold uppercase ${
                                    cp.status === "sent"
                                      ? "bg-emerald-950 text-emerald-300 border border-emerald-800"
                                      : cp.status === "scheduled"
                                      ? "bg-cyan-950 text-cyan-300 border border-cyan-800"
                                      : "bg-slate-800 text-slate-400"
                                  }`}
                                >
                                  {cp.status === "skipped_past" ? "past" : cp.status}
                                </span>
                              </div>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </div>

          {/* Section: Activity & Lifetime Metrics */}
          <div>
            <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-3 flex items-center gap-2">
              <Clock className="w-4 h-4 text-emerald-400" />
              Activity & Lifetime Engagement History
            </h3>
            <div className="bg-slate-900/40 border border-slate-800 rounded-xl p-4 space-y-3">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-2 border-b border-slate-800/60 text-xs">
                <span className="text-slate-400">Last Added Document:</span>
                <span className="font-medium text-cyan-300 mt-1 sm:mt-0">
                  {user.lastAddedDocumentTitle ? (
                    `"${user.lastAddedDocumentTitle}" (${user.lastAddedDocumentCategory || "General"})`
                  ) : (
                    <span className="text-slate-500 italic">No document added yet</span>
                  )}
                </span>
              </div>

              <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-2 border-b border-slate-800/60 text-xs">
                <span className="text-slate-400">Last Active:</span>
                <span className="font-medium text-slate-200 mt-1 sm:mt-0 font-mono">
                  {formatExactDate(user.lastActiveAt)}
                </span>
              </div>

              <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-2 border-b border-slate-800/60 text-xs">
                <span className="text-slate-400">Daily Active Time (Today):</span>
                <span className="font-semibold text-emerald-400 mt-1 sm:mt-0">
                  {formatDuration(user.dailyActiveTimeSeconds)}
                </span>
              </div>

              <div className="flex flex-col sm:flex-row sm:items-center justify-between text-xs">
                <span className="text-slate-400">Total Lifetime Active Time:</span>
                <span className="font-semibold text-amber-400 mt-1 sm:mt-0">
                  {formatDuration(user.totalActiveTimeSeconds)}
                </span>
              </div>
            </div>
          </div>

          {/* Section: Device Model, OS & Hardware Specs */}
          <div>
            <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-3 flex items-center gap-2">
              <Smartphone className="w-4 h-4 text-indigo-400" />
              Device Hardware & App Environment
            </h3>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              <div className="bg-slate-900/40 border border-slate-800 rounded-xl p-3 space-y-1">
                <div className="text-slate-500 text-[11px]">Device Hardware Model</div>
                <div className="font-medium text-white flex items-center gap-1.5">
                  <Smartphone className="w-3.5 h-3.5 text-indigo-400" />
                  <span>{user.deviceModel || "Unknown Device"}</span>
                </div>
              </div>

              <div className="bg-slate-900/40 border border-slate-800 rounded-xl p-3 space-y-1">
                <div className="text-slate-500 text-[11px]">Operating System</div>
                <div className="font-medium text-white">{user.androidVersion || "Android"}</div>
              </div>

              <div className="bg-slate-900/40 border border-slate-800 rounded-xl p-3 space-y-1">
                <div className="text-slate-500 text-[11px]">Zenvora App Version</div>
                <div className="font-semibold text-cyan-400 font-mono">v{user.appVersion}</div>
              </div>

              <div className="bg-slate-900/40 border border-slate-800 rounded-xl p-3 space-y-1">
                <div className="text-slate-500 text-[11px]">Country & Language</div>
                <div className="font-medium text-white">{user.country || "IN"} ({user.language || "en"})</div>
              </div>
            </div>
          </div>
        </div>

        {/* Confirmation Modal for User Deletion */}
        {showDeleteConfirm && (
          <div className="p-4 bg-rose-950/90 border-t border-rose-800 flex flex-col sm:flex-row items-center justify-between gap-3 text-xs">
            <div className="text-rose-200">
              <span className="font-bold">⚠️ Delete User Permanently?</span>
              <p className="text-[11px] text-rose-300 mt-0.5">
                This will delete user <strong>{user.name}</strong> from Firestore and Auth. This action cannot be undone.
              </p>
            </div>
            <div className="flex items-center gap-2 shrink-0">
              <button
                type="button"
                disabled={isDeletingUser}
                onClick={() => setShowDeleteConfirm(false)}
                className="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 text-xs font-semibold"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={isDeletingUser}
                onClick={handleDeleteUser}
                className="px-3 py-1.5 rounded-lg bg-rose-600 hover:bg-rose-500 text-white text-xs font-bold shadow-md shadow-rose-950 flex items-center gap-1"
              >
                {isDeletingUser ? "Deleting..." : "Yes, Delete User"}
              </button>
            </div>
          </div>
        )}

        {/* Footer */}
        <div className="p-4 bg-slate-900/90 border-t border-slate-800 flex justify-between items-center text-xs flex-wrap gap-2">
          <div className="flex items-center gap-3">
            <span className="text-slate-500 font-mono text-[11px]">UID: {user.uid}</span>
            {!showDeleteConfirm && (
              <button
                type="button"
                onClick={() => setShowDeleteConfirm(true)}
                className="px-2.5 py-1 rounded bg-rose-950/40 hover:bg-rose-900/60 text-rose-400 hover:text-rose-200 border border-rose-800/40 text-[11px] font-semibold transition-colors flex items-center gap-1"
              >
                <Trash2 className="w-3 h-3" />
                Delete User
              </button>
            )}
          </div>
          <Button variant="secondary" size="sm" onClick={onClose}>
            Close Window
          </Button>
        </div>
      </div>
    </div>
  );
}
