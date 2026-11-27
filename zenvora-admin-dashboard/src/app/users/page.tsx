"use client";

import React, { useEffect, useState, useMemo } from "react";
import { DashboardLayout } from "../../components/layout/DashboardLayout";
import { Card } from "../../components/ui/Card";
import { Badge } from "../../components/ui/Badge";
import { Button } from "../../components/ui/Button";
import {
  Users,
  Bell,
  BellOff,
  FileText,
  Clock,
  Phone,
  Mail,
  Smartphone,
  Folder,
  Search,
  RefreshCw,
  Star,
  Sparkles,
  Gift,
  Check,
  X,
  ExternalLink,
  Zap,
  SlidersHorizontal,
  ChevronDown,
  ArrowUpDown,
  Send,
  Crown,
  Cake,
  Trash2,
  ShieldAlert,
  CheckSquare,
  Square,
  Calendar,
  Layers,
} from "lucide-react";
import { useAuth } from "../../lib/auth/auth-context";
import {
  UserTelemetryItem,
  UsersSummary,
  getCachedUsers,
  loadUserTelemetry,
  subscribeUserTelemetry,
  updateUserRemoteControls,
  updateUserSubscription,
  getSubscriptionTimeRemaining,
  deleteUserFromDatabase,
} from "../../lib/services/user-telemetry-store";
import { isBirthdayToday, isUpcomingBirthday, calculateAge } from "../../lib/utils/birthday";
import { UserDetailsModal } from "../../components/users/UserDetailsModal";

function formatBytes(bytes: number): string {
  if (bytes === 0) return "0 B";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + " " + sizes[i];
}

function formatTimeAgo(timestamp?: number): string {
  if (!timestamp || timestamp <= 0) return "Never";
  const seconds = Math.floor((Date.now() - timestamp) / 1000);
  if (seconds < 60) return `${Math.max(1, seconds)}s ago`;
  const minutes = Math.floor(seconds / 60);
  if (minutes < 60) return `${minutes}m ago`;
  const hours = Math.floor(seconds / 60);
  if (hours < 24) return `${hours}h ago`;
  const days = Math.floor(hours / 24);
  if (days < 30) return `${days}d ago`;
  return new Date(timestamp).toLocaleDateString();
}

function formatDuration(seconds?: number): string {
  const sec = seconds || 0;
  if (sec <= 0) return "< 1 min";
  if (sec < 60) return `${sec}s`;
  const m = Math.floor(sec / 60);
  const remainingSec = sec % 60;
  if (m < 60) return remainingSec > 0 ? `${m}m ${remainingSec}s` : `${m}m`;
  const h = Math.floor(m / 60);
  const remainingM = m % 60;
  if (h < 24) return remainingM > 0 ? `${h}h ${remainingM}m` : `${h}h`;
  const d = Math.floor(h / 24);
  const remainingH = h % 24;
  return remainingH > 0 ? `${d}d ${remainingH}h` : `${d}d`;
}

type FunnelFilter =
  | "all"
  | "no_default_pdf"
  | "expiring_docs"
  | "inactive_7d"
  | "guests"
  | "birthdays_today"
  | "rate_pending"
  | "pro_active"
  | "inactive_uninstalled"
  | "deleted_accounts"
  | "referrers"
  | "low_credits";

type SortOption = "lastActive" | "activeTime" | "credits" | "docsCount" | "name";

export default function UsersDirectoryPage() {
  const { getIdToken } = useAuth();

  const [users, setUsers] = useState<UserTelemetryItem[]>(() => getCachedUsers().users);
  const [summary, setSummary] = useState<UsersSummary | null>(() => getCachedUsers().summary);
  const [loading, setLoading] = useState(() => getCachedUsers().users.length === 0);
  const [searchQuery, setSearchQuery] = useState("");
  const [funnelFilter, setFunnelFilter] = useState<FunnelFilter>("all");
  const [sortBy, setSortBy] = useState<SortOption>("lastActive");
  const [selectedUser, setSelectedUser] = useState<UserTelemetryItem | null>(null);
  const [actionFeedback, setActionFeedback] = useState<string | null>(null);

  // Multi-selection state
  const [selectedUserIds, setSelectedUserIds] = useState<Set<string>>(new Set());

  // Direct Message Composer State
  const [isComposerOpen, setIsComposerOpen] = useState(false);
  const [composerRecipients, setComposerRecipients] = useState<string[]>([]);
  const [composerTitle, setComposerTitle] = useState("");
  const [composerBody, setComposerBody] = useState("");
  const [composerButton, setComposerButton] = useState("Open Zenvora");
  const [composerUrl, setComposerUrl] = useState("zenvora://home");
  const [isScheduledMode, setIsScheduledMode] = useState(false);
  const [scheduleDateTime, setScheduleDateTime] = useState("");
  const [isSendingMessage, setIsSendingMessage] = useState(false);

  // Check URL params for filter=rate_pending or filter=birthdays_today
  useEffect(() => {
    if (typeof window !== "undefined") {
      const params = new URLSearchParams(window.location.search);
      const f = params.get("filter");
      if (f === "rate_pending") setFunnelFilter("rate_pending");
      if (f === "birthdays_today") setFunnelFilter("birthdays_today");
      if (f === "inactive") setFunnelFilter("inactive_7d");
    }
  }, []);

  const refreshData = async (force = true) => {
    if (users.length === 0) setLoading(true);
    try {
      const res = await loadUserTelemetry(getIdToken, force);
      setUsers(res.users);
      setSummary(res.summary);
    } catch (err: unknown) {
      console.error("Users load failed:", err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const unsubscribe = subscribeUserTelemetry((updatedUsers, updatedSummary) => {
      setUsers(updatedUsers);
      setSummary(updatedSummary);
    });

    refreshData(false);
    return () => unsubscribe();
  }, []);

  // One-click remote action handlers
  const handleToggleAds = async (user: UserTelemetryItem) => {
    const nextVal = !user.adsDisabled;
    await updateUserRemoteControls(user.uid, { adsDisabled: nextVal });
    setActionFeedback(nextVal ? `🚫 Ads disabled for ${user.name}` : `✅ Ads enabled for ${user.name}`);
    setTimeout(() => setActionFeedback(null), 3000);
  };

  const handleGrantCredits = async (user: UserTelemetryItem, amount = 5, customMsg?: string) => {
    const nextVal = (user.aiCreditsRemaining || 0) + amount;
    await updateUserRemoteControls(user.uid, { aiCreditsRemaining: nextVal });
    setActionFeedback(customMsg || `⚡ +${amount} credits granted to ${user.name}!`);
    setTimeout(() => setActionFeedback(null), 3000);
  };

  const handleGrantPro = async (user: UserTelemetryItem, months = 1) => {
    const res = await updateUserSubscription(user.uid, "pro_monthly", months, getIdToken);
    if (res.success) {
      setActionFeedback(`👑 Granted 1-Month Pro to ${user.name}!`);
      refreshData(true);
    } else {
      setActionFeedback(`❌ Failed to grant Pro: ${res.error}`);
    }
    setTimeout(() => setActionFeedback(null), 3500);
  };

  const handleRevokePro = async (user: UserTelemetryItem) => {
    if (!window.confirm(`Are you sure you want to revoke Pro from "${user.name}" immediately?`)) {
      return;
    }
    const res = await updateUserSubscription(user.uid, "free", 0, getIdToken);
    if (res.success) {
      setActionFeedback(`✅ Pro plan revoked for ${user.name} (reverted to Free).`);
      refreshData(true);
    } else {
      setActionFeedback(`❌ Failed to revoke Pro: ${res.error}`);
    }
    setTimeout(() => setActionFeedback(null), 3500);
  };

  const handleApproveReview = async (user: UserTelemetryItem) => {
    const nextCredits = (user.aiCreditsRemaining || 0) + 3;
    await updateUserRemoteControls(user.uid, {
      questRateUsClaimed: true,
      questRateUsStatus: "CLAIMED",
      aiCreditsRemaining: nextCredits,
    });
    setActionFeedback(`⭐ Approved review for ${user.name}! +3 Credits added.`);
    setTimeout(() => setActionFeedback(null), 3500);
  };

  const handleDeleteUserDirect = async (u: UserTelemetryItem) => {
    if (!window.confirm(`⚠️ Are you sure you want to permanently delete user "${u.name}" (${u.uid})?\n\nThis removes their account from database and auth.`)) {
      return;
    }
    const res = await deleteUserFromDatabase(u.uid, getIdToken);
    if (res.success) {
      setActionFeedback(`🗑️ Deleted user ${u.name}`);
      setTimeout(() => setActionFeedback(null), 3000);
      refreshData(true);
    } else {
      alert(`Failed to delete user: ${res.error || "Unknown error"}`);
    }
  };

  // Birthdays & Segment calculations
  const todayBirthdays = useMemo(() => users.filter((u) => !u.isDeleted && isBirthdayToday(u.birthDate)), [users]);
  const upcomingBirthdays = useMemo(() => users.filter((u) => !u.isDeleted && isUpcomingBirthday(u.birthDate, 7).isUpcoming), [users]);
  const countRatePending = useMemo(() => users.filter((u) => u.questRateUsStatus === "PENDING_REVIEW").length, [users]);
  const countProUsers = useMemo(() => users.filter((u) => (u.subscriptionTier && u.subscriptionTier !== "free") || u.isPremium).length, [users]);
  
  const sevenDaysAgo = Date.now() - 7 * 24 * 60 * 60 * 1000;
  const countInactive7d = useMemo(() => {
    return users.filter((u) => !u.isDeleted && (u.lastActiveAt || 0) <= sevenDaysAgo).length;
  }, [users, sevenDaysAgo]);

  const countInactiveOrUninstalled = useMemo(() => {
    const fourteenDaysAgo = Date.now() - 14 * 24 * 60 * 60 * 1000;
    return users.filter((u) => !u.isDeleted && (u.isAppUninstalled || (u.lastActiveAt || 0) < fourteenDaysAgo)).length;
  }, [users]);
  
  const countDeleted = useMemo(() => users.filter((u) => u.isDeleted).length, [users]);
  const countGuests = useMemo(() => users.filter((u) => !u.isDeleted && (u.isGuest || u.authProvider === "guest")).length, [users]);
  const countReferrers = useMemo(() => users.filter((u) => (u.totalReferralsCount || 0) > 0).length, [users]);
  const countLowCredits = useMemo(() => users.filter((u) => (u.aiCreditsRemaining ?? 1) <= 0).length, [users]);
  const countNoDefaultPdf = useMemo(() => users.filter((u) => !u.isDeleted && !u.isDefaultPdfViewer && !u.questDefaultPdfClaimed).length, [users]);
  
  const now = Date.now();
  const thirtyDaysAhead = now + 30 * 24 * 3600 * 1000;
  const countExpiringDocs = useMemo(() => {
    return users.filter((u) => !u.isDeleted && Array.isArray(u.activeReminders) && u.activeReminders.some((r) => {
      const exp = Number(r.expiryTimestamp || 0);
      return exp > 0 && exp <= thirtyDaysAhead;
    })).length;
  }, [users, thirtyDaysAhead]);

  // Filtering
  const filteredUsers = useMemo(() => {
    const q = searchQuery.toLowerCase().trim();
    const fourteenDaysAgo = Date.now() - 14 * 24 * 60 * 60 * 1000;

    return users.filter((u) => {
      // Search
      if (q) {
        const matchesName = u.name.toLowerCase().includes(q);
        const matchesEmail = u.email.toLowerCase().includes(q);
        const matchesPhone = (u.phoneNumber || "").includes(q);
        const matchesUid = u.uid.toLowerCase().includes(q);
        const matchesDevice = (u.deviceModel || "").toLowerCase().includes(q);
        const matchesBday = (u.birthDate || "").toLowerCase().includes(q);
        if (!matchesName && !matchesEmail && !matchesPhone && !matchesUid && !matchesDevice && !matchesBday) {
          return false;
        }
      }

      // Funnel Tab Filter
      if (funnelFilter === "no_default_pdf") return !u.isDeleted && !u.isDefaultPdfViewer && !u.questDefaultPdfClaimed;
      if (funnelFilter === "expiring_docs") {
        return !u.isDeleted && Array.isArray(u.activeReminders) && u.activeReminders.some((r) => {
          const exp = Number(r.expiryTimestamp || 0);
          return exp > 0 && exp <= thirtyDaysAhead;
        });
      }
      if (funnelFilter === "inactive_7d") return !u.isDeleted && (u.lastActiveAt || 0) <= sevenDaysAgo;
      if (funnelFilter === "guests") return !u.isDeleted && Boolean(u.isGuest || u.authProvider === "guest");
      if (funnelFilter === "birthdays_today") return isBirthdayToday(u.birthDate);
      if (funnelFilter === "rate_pending") return u.questRateUsStatus === "PENDING_REVIEW";
      if (funnelFilter === "pro_active") return (u.subscriptionTier && u.subscriptionTier !== "free") || u.isPremium;
      if (funnelFilter === "inactive_uninstalled") return !u.isDeleted && (u.isAppUninstalled || (u.lastActiveAt || 0) < fourteenDaysAgo);
      if (funnelFilter === "deleted_accounts") return Boolean(u.isDeleted);
      if (funnelFilter === "referrers") return (u.totalReferralsCount || 0) > 0;
      if (funnelFilter === "low_credits") return (u.aiCreditsRemaining ?? 1) <= 0;

      return true;
    });
  }, [users, searchQuery, funnelFilter, sevenDaysAgo]);

  // Sorting
  const sortedUsers = useMemo(() => {
    return [...filteredUsers].sort((a, b) => {
      if (sortBy === "lastActive") return b.lastActiveAt - a.lastActiveAt;
      if (sortBy === "activeTime") return (b.totalActiveTimeSeconds || 0) - (a.totalActiveTimeSeconds || 0);
      if (sortBy === "credits") return (b.aiCreditsRemaining ?? 1) - (a.aiCreditsRemaining ?? 1);
      if (sortBy === "docsCount") return b.totalDocumentsCount - a.totalDocumentsCount;
      if (sortBy === "name") return a.name.localeCompare(b.name);
      return 0;
    });
  }, [filteredUsers, sortBy]);

  // Multi-selection handlers
  const isAllSelected = sortedUsers.length > 0 && sortedUsers.every((u) => selectedUserIds.has(u.uid));

  const toggleSelectAll = () => {
    if (isAllSelected) {
      setSelectedUserIds(new Set());
    } else {
      const allIds = new Set(sortedUsers.map((u) => u.uid));
      setSelectedUserIds(allIds);
    }
  };

  const toggleSelectUser = (uid: string) => {
    const next = new Set(selectedUserIds);
    if (next.has(uid)) {
      next.delete(uid);
    } else {
      next.add(uid);
    }
    setSelectedUserIds(next);
  };

  // Open Message Composer for specific user IDs
  const openMessageComposer = (targetIds: string[], defaultTitle = "", defaultBody = "") => {
    setComposerRecipients(targetIds);
    let title = defaultTitle;
    let body = defaultBody;
    let button = "Open Zenvora";
    let url = "zenvora://home";

    if (!title) {
      if (funnelFilter === "no_default_pdf") {
        title = "⚡ Set Default PDF Viewer & Claim +2 Credits! 🎁";
        body = "Hey {{name}}, make opening documents instant! Set Zenvora as your default PDF viewer and get +2 Free AI Credits.";
        button = "Set Default PDF";
        url = "zenvora://settings/default_pdf";
      } else if (funnelFilter === "expiring_docs") {
        title = "⚠️ Document Expiry Reminder!";
        body = "Hey {{name}}, one of your important documents is expiring soon. Renew it now to avoid penalties!";
        button = "View Document";
        url = "zenvora://reminders";
      } else if (funnelFilter === "inactive_7d") {
        title = "We miss you on Zenvora! 📂";
        body = "Hey {{name}}, keep your important files and ID proofs safe & ready offline. Tap here to open your vault!";
        button = "Open Zenvora";
        url = "zenvora://home";
      } else {
        title = "Your documents are securely stored 🛡️";
        body = "Hey {{name}}, don't forget to organize your latest files and receipts in Zenvora today!";
      }
    }

    setComposerTitle(title);
    setComposerBody(body);
    setComposerButton(button);
    setComposerUrl(url);
    setIsScheduledMode(false);
    setScheduleDateTime("");
    setIsComposerOpen(true);
  };

  const openMessageInactiveUsers = () => {
    const inactiveIds = users
      .filter((u) => !u.isDeleted && (u.lastActiveAt || 0) <= sevenDaysAgo)
      .map((u) => u.uid);

    if (inactiveIds.length === 0) {
      alert("No inactive users found in the 7+ days segment.");
      return;
    }

    openMessageComposer(
      inactiveIds,
      "We miss you on Zenvora! 📂",
      "Hey {{name}}, keep your important files and ID proofs safe & ready offline. Tap here to open your vault!"
    );
  };

  // Bulk Pro grant/revoke
  const handleBulkGrantPro = async () => {
    if (selectedUserIds.size === 0) return;
    if (!window.confirm(`Grant 1-Month Pro to all ${selectedUserIds.size} selected user(s)?`)) return;

    let success = 0;
    for (const uid of Array.from(selectedUserIds)) {
      const res = await updateUserSubscription(uid, "pro_monthly", 1, getIdToken);
      if (res.success) success++;
    }
    setActionFeedback(`👑 Granted 1-Month Pro to ${success} user(s)!`);
    setTimeout(() => setActionFeedback(null), 3500);
    refreshData(true);
  };

  const handleBulkRevokePro = async () => {
    if (selectedUserIds.size === 0) return;
    if (!window.confirm(`⚠️ Revoke Pro access from all ${selectedUserIds.size} selected user(s) immediately?`)) return;

    let success = 0;
    for (const uid of Array.from(selectedUserIds)) {
      const res = await updateUserSubscription(uid, "free", 0, getIdToken);
      if (res.success) success++;
    }
    setActionFeedback(`✅ Revoked Pro from ${success} user(s).`);
    setTimeout(() => setActionFeedback(null), 3500);
    refreshData(true);
  };

  const handleSendComposerNotification = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!composerTitle || !composerBody || composerRecipients.length === 0) return;

    setIsSendingMessage(true);
    try {
      const token = await getIdToken();
      const payload: any = {
        title: composerTitle,
        body: composerBody,
        targetType: "specific",
        targetUserIds: composerRecipients,
        buttonText: composerButton || undefined,
        targetUrl: composerUrl || undefined,
        useUserNameTemplate: true,
      };

      if (isScheduledMode && scheduleDateTime) {
        const ts = new Date(scheduleDateTime).getTime();
        if (ts && ts > Date.now()) {
          payload.scheduledFor = ts;
        } else {
          alert("Please pick a valid future date and time for scheduled send.");
          setIsSendingMessage(false);
          return;
        }
      }

      const res = await fetch("/api/notifications/send", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: JSON.stringify(payload),
      });

      const data = await res.json();
      if (res.ok && data.success) {
        if (data.scheduled) {
          setActionFeedback(`⏰ Push scheduled for ${data.scheduledDateStr || "selected time"} to ${composerRecipients.length} user(s)!`);
        } else {
          setActionFeedback(`🚀 Dispatched to ${data.sentCount ?? composerRecipients.length} user(s)!`);
        }
        setIsComposerOpen(false);
        setSelectedUserIds(new Set());
        setTimeout(() => setActionFeedback(null), 4000);
      } else {
        alert("Failed to send: " + (data.error || "Unknown error"));
      }
    } catch (err: any) {
      alert("Error dispatching: " + err.message);
    } finally {
      setIsSendingMessage(false);
    }
  };

  return (
    <DashboardLayout title="All Users Directory" subtitle="Telemetry, Multi-Select & Remote Actions">
      <div className="space-y-6">
        {/* Top Header */}
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 pb-2 border-b border-slate-800/80">
          <div>
            <div className="flex items-center gap-2">
              <span className="text-xs font-semibold text-cyan-400 tracking-wider uppercase">
                Registered User Base ({users.length})
              </span>
              {loading && <RefreshCw className="w-3.5 h-3.5 text-cyan-400 animate-spin" />}
            </div>
            <p className="text-xs text-slate-400 mt-0.5">
              Multi-select users to message directly, revoke/grant Pro, or re-engage inactive users.
            </p>
          </div>

          <div className="flex items-center gap-2 flex-wrap">
            {/* Quick Action: Inactive Users */}
            <button
              onClick={openMessageInactiveUsers}
              className="px-3.5 py-2 rounded-xl bg-gradient-to-r from-purple-700 to-indigo-600 hover:from-purple-600 hover:to-indigo-500 text-white text-xs font-bold shadow-md shadow-purple-950 flex items-center gap-2 transition-all cursor-pointer"
            >
              <Clock className="w-3.5 h-3.5 text-purple-200" />
              <span>⚡ Message Inactive ({countInactive7d})</span>
            </button>

            <Button
              variant="outline"
              size="sm"
              onClick={() => refreshData(true)}
              disabled={loading}
              className="flex items-center gap-1.5"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin" : ""}`} />
              <span>Sync</span>
            </Button>
          </div>
        </div>

        {/* Global Action Feedback Toast */}
        {actionFeedback && (
          <div className="p-3.5 rounded-xl bg-cyan-950/80 border border-cyan-500/50 text-cyan-200 text-xs font-semibold shadow-lg flex items-center justify-between animate-fade-in">
            <span>{actionFeedback}</span>
            <button onClick={() => setActionFeedback(null)} className="text-cyan-400 hover:text-white">
              <X className="w-4 h-4" />
            </button>
          </div>
        )}

        {/* Clean, Segmented Filter Tabs */}
        <div className="flex items-center gap-2 overflow-x-auto pb-2 scrollbar-none">
          <button
            onClick={() => setFunnelFilter("all")}
            className={`px-3.5 py-2 rounded-xl text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "all"
                ? "bg-cyan-600 text-white shadow-md shadow-cyan-900/40"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <Users className="w-3.5 h-3.5" />
            <span>All Users ({users.length})</span>
          </button>

          {/* No Default PDF tab (Upfront Priority) */}
          <button
            onClick={() => setFunnelFilter("no_default_pdf")}
            className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "no_default_pdf"
                ? "bg-cyan-500 text-slate-950 font-black shadow-md shadow-cyan-900/40"
                : "bg-cyan-950/40 text-cyan-300 border border-cyan-500/50 hover:bg-cyan-900/40"
            }`}
          >
            <FileText className="w-3.5 h-3.5" />
            <span>📄 No Default PDF ({countNoDefaultPdf})</span>
          </button>

          {/* Expiring Docs (< 30d) tab */}
          <button
            onClick={() => setFunnelFilter("expiring_docs")}
            className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "expiring_docs"
                ? "bg-amber-500 text-slate-950 font-black shadow-md shadow-amber-900/40"
                : "bg-amber-950/40 text-amber-300 border border-amber-500/50 hover:bg-amber-900/40"
            }`}
          >
            <Clock className="w-3.5 h-3.5" />
            <span>⏰ Expiring Docs ({countExpiringDocs})</span>
          </button>

          {/* Inactive 7d+ tab */}
          <button
            onClick={() => setFunnelFilter("inactive_7d")}
            className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "inactive_7d"
                ? "bg-purple-600 text-white shadow-md shadow-purple-900/40"
                : "bg-purple-950/40 text-purple-300 border border-purple-500/50 hover:bg-purple-900/40"
            }`}
          >
            <Clock className="w-3.5 h-3.5" />
            <span>💤 Inactive 7d+ ({countInactive7d})</span>
          </button>

          {countProUsers > 0 && (
            <button
              onClick={() => setFunnelFilter("pro_active")}
              className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
                funnelFilter === "pro_active"
                  ? "bg-amber-600 text-white shadow-md shadow-amber-900/40"
                  : "bg-amber-950/40 text-amber-300 border border-amber-500/50 hover:bg-amber-900/40"
              }`}
            >
              <Crown className="w-3.5 h-3.5" />
              <span>👑 Pro VIP ({countProUsers})</span>
            </button>
          )}

          {countRatePending > 0 && (
            <button
              onClick={() => setFunnelFilter("rate_pending")}
              className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 animate-pulse ${
                funnelFilter === "rate_pending"
                  ? "bg-amber-500 text-slate-950 shadow-md shadow-amber-900/40"
                  : "bg-amber-950/40 text-amber-300 border border-amber-500/50 hover:bg-amber-900/40"
              }`}
            >
              <Star className="w-3.5 h-3.5 fill-current" />
              <span>⭐ Pending Reviews ({countRatePending})</span>
            </button>
          )}

          {todayBirthdays.length > 0 && (
            <button
              onClick={() => setFunnelFilter("birthdays_today")}
              className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
                funnelFilter === "birthdays_today"
                  ? "bg-pink-600 text-white shadow-md shadow-pink-900/40"
                  : "bg-pink-950/40 text-pink-300 border border-pink-500/50 hover:bg-pink-900/40"
              }`}
            >
              <Cake className="w-3.5 h-3.5" />
              <span>🎂 Birthdays ({todayBirthdays.length})</span>
            </button>
          )}

          <button
            onClick={() => setFunnelFilter("guests")}
            className={`px-3.5 py-2 rounded-xl text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "guests"
                ? "bg-indigo-600 text-white shadow-md shadow-indigo-900/30"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <Users className="w-3.5 h-3.5" />
            <span>Guests ({countGuests})</span>
          </button>
        </div>

        {/* Search, Sort, and Multi-Select Header Bar */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-slate-900/70 p-3 rounded-2xl border border-slate-800">
          <div className="flex items-center gap-3 flex-1 flex-wrap">
            {/* Select All Checkbox */}
            <button
              onClick={toggleSelectAll}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 text-xs font-semibold border border-slate-700 transition-colors cursor-pointer"
            >
              {isAllSelected ? (
                <CheckSquare className="w-4 h-4 text-cyan-400" />
              ) : (
                <Square className="w-4 h-4 text-slate-500" />
              )}
              <span>{isAllSelected ? "Deselect All" : `Select All (${sortedUsers.length})`}</span>
            </button>

            {/* Direct Message Selected Action Button */}
            {selectedUserIds.size > 0 && (
              <button
                onClick={() => openMessageComposer(Array.from(selectedUserIds))}
                className="flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg bg-gradient-to-r from-cyan-600 to-blue-600 hover:from-cyan-500 hover:to-blue-500 text-white text-xs font-bold shadow-md shadow-cyan-950 transition-all cursor-pointer animate-fade-in"
              >
                <Send className="w-3.5 h-3.5" />
                <span>Message Selected ({selectedUserIds.size})</span>
              </button>
            )}

            {/* Search Input */}
            <div className="relative flex-1 max-w-md">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                placeholder="Search by name, email, phone, UID, device..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl pl-9 pr-4 py-2 text-xs text-slate-200 placeholder-slate-500 focus:outline-none focus:border-cyan-500"
              />
              {searchQuery && (
                <button
                  onClick={() => setSearchQuery("")}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-500 hover:text-white"
                >
                  <X className="w-3.5 h-3.5" />
                </button>
              )}
            </div>
          </div>

          {/* Sort Dropdown */}
          <div className="flex items-center gap-2">
            <span className="text-xs text-slate-400 flex items-center gap-1">
              <ArrowUpDown className="w-3.5 h-3.5 text-cyan-400" /> Sort:
            </span>
            <select
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value as SortOption)}
              className="bg-slate-950 border border-slate-800 text-xs text-slate-200 rounded-xl px-3 py-2 focus:outline-none focus:border-cyan-500 cursor-pointer"
            >
              <option value="lastActive">Most Recently Active</option>
              <option value="activeTime">Highest Screen Time</option>
              <option value="credits">AI Credits Balance</option>
              <option value="docsCount">Total Documents Count</option>
              <option value="name">Name (Alphabetical)</option>
            </select>
          </div>
        </div>

        {/* Users List Cards */}
        {sortedUsers.length === 0 ? (
          <div className="p-12 text-center rounded-2xl bg-slate-900/50 border border-slate-800 space-y-3">
            <Users className="w-10 h-10 text-slate-600 mx-auto" />
            <h3 className="text-sm font-bold text-slate-300">No users found</h3>
            <p className="text-xs text-slate-500">
              No registered user matches your current search criteria or filter.
            </p>
          </div>
        ) : (
          <div className="space-y-3 pb-24">
            {sortedUsers.map((u) => {
              const isSelected = selectedUserIds.has(u.uid);
              const isPro = (u.subscriptionTier && u.subscriptionTier !== "free") || u.isPremium;
              const isReviewPending = u.questRateUsStatus === "PENDING_REVIEW";
              const isBdayToday = isBirthdayToday(u.birthDate);
              const isInactive = !u.isDeleted && (Date.now() - (u.lastActiveAt || 0) >= sevenDaysAgo);

              return (
                <div
                  key={u.uid}
                  className={`p-4 rounded-xl border transition-all ${
                    isSelected
                      ? "bg-slate-900 border-cyan-500 shadow-lg shadow-cyan-950/30"
                      : u.isDeleted
                      ? "bg-slate-950/60 border-rose-900/40 opacity-75"
                      : isBdayToday
                      ? "bg-slate-950 border-pink-500/50 shadow-md shadow-pink-950/20"
                      : isReviewPending
                      ? "bg-slate-950 border-amber-500/50 shadow-md shadow-amber-950/20"
                      : isPro
                      ? "bg-slate-950 border-amber-500/30 hover:border-amber-500/60"
                      : "bg-slate-950 border-slate-800/80 hover:border-slate-700"
                  }`}
                >
                  <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                    {/* User Selection Checkbox + Profile */}
                    <div className="flex items-start gap-3.5">
                      <button
                        onClick={() => toggleSelectUser(u.uid)}
                        className="mt-1 p-1 text-slate-400 hover:text-cyan-400 transition-colors cursor-pointer"
                        title={isSelected ? "Deselect" : "Select user"}
                      >
                        {isSelected ? (
                          <CheckSquare className="w-5 h-5 text-cyan-400" />
                        ) : (
                          <Square className="w-5 h-5 text-slate-600 hover:text-slate-400" />
                        )}
                      </button>

                      {u.photoUrl ? (
                        <img
                          src={u.photoUrl}
                          alt={u.name}
                          className="w-12 h-12 rounded-xl object-cover border border-slate-700 shrink-0"
                        />
                      ) : (
                        <div className="w-12 h-12 rounded-xl bg-gradient-to-br from-indigo-600 to-violet-700 text-white font-bold flex items-center justify-center text-lg shadow shrink-0">
                          {(u.name.charAt(0) || "U").toUpperCase()}
                        </div>
                      )}

                      <div className="space-y-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <h3 className="font-bold text-white text-sm tracking-tight">{u.name}</h3>

                          {/* Status Badges */}
                          {isPro && (
                            <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-amber-500/20 text-amber-300 border border-amber-500/50 flex items-center gap-1">
                              <Crown className="w-3 h-3 text-amber-400" />
                              <span>PRO VIP</span>
                            </span>
                          )}

                          {(u.isGuest || u.authProvider === "guest") && (
                            <span className="px-1.5 py-0.5 rounded bg-amber-500/20 text-amber-300 border border-amber-500/40 text-[10px] font-bold">
                              GUEST
                            </span>
                          )}

                          {u.isDeleted ? (
                            <span className="px-1.5 py-0.5 rounded bg-rose-950/80 text-rose-300 border border-rose-800 text-[10px] font-bold">
                              🛑 Deleted
                            </span>
                          ) : isBdayToday ? (
                            <span className="px-2 py-0.5 rounded-full bg-pink-500/20 text-pink-300 border border-pink-500/40 text-[10px] font-extrabold animate-pulse">
                              🎉 Birthday Today!
                            </span>
                          ) : isInactive ? (
                            <span className="px-1.5 py-0.5 rounded bg-purple-950/80 text-purple-300 border border-purple-800 text-[10px] font-bold">
                              💤 Inactive 7d+
                            </span>
                          ) : (
                            <span className="px-1.5 py-0.5 rounded bg-emerald-950/80 text-emerald-300 border border-emerald-800 text-[10px] font-bold">
                              🟢 Active
                            </span>
                          )}

                          {u.adsDisabled && (
                            <span className="px-1.5 py-0.5 rounded bg-amber-500/20 text-amber-300 border border-amber-500/30 text-[9px] font-bold">
                              VIP (Ad-Free)
                            </span>
                          )}

                          <span className="text-[10px] text-slate-500 font-mono">
                            {formatTimeAgo(u.lastActiveAt)}
                          </span>
                        </div>

                        {/* Contact & Device details */}
                        <div className="flex items-center gap-3 text-xs text-slate-400 flex-wrap">
                          {u.email && <span className="text-slate-300">{u.email}</span>}
                          {u.phoneNumber && (
                            <span className="text-cyan-400 font-mono">{u.phoneNumber}</span>
                          )}
                          <span className="text-slate-500">
                            {u.deviceModel} • v{u.appVersion}
                          </span>
                        </div>
                      </div>
                    </div>

                    {/* Stats & Actions */}
                    <div className="flex items-center gap-4 flex-wrap lg:flex-nowrap justify-between lg:justify-end">
                      {/* Stats */}
                      <div className="flex items-center gap-4 text-xs">
                        <div>
                          <div className="text-[10px] text-slate-500">AI Credits</div>
                          <div className="font-bold text-violet-400 font-mono text-sm">
                            {u.aiCreditsRemaining ?? 1}
                          </div>
                        </div>

                        <div>
                          <div className="text-[10px] text-slate-500">Screen Time</div>
                          <div className="font-semibold text-emerald-400 font-mono">
                            {formatDuration(u.totalActiveTimeSeconds)}
                          </div>
                        </div>

                        <div>
                          <div className="text-[10px] text-slate-500">Docs</div>
                          <div className="font-medium text-white font-mono">
                            {u.totalDocumentsCount}
                          </div>
                        </div>
                      </div>

                      {/* Action Buttons */}
                      <div className="flex items-center gap-2">
                        {/* Direct Message User */}
                        <button
                          onClick={() => openMessageComposer([u.uid], `Update for ${u.name}`, `Hey ${u.name}, `)}
                          className="px-2.5 py-1.5 rounded-lg bg-indigo-950/60 hover:bg-indigo-900 text-indigo-300 border border-indigo-700/60 text-xs font-semibold flex items-center gap-1 transition-colors cursor-pointer"
                          title="Send Direct Push Notification"
                        >
                          <Send className="w-3.5 h-3.5 text-indigo-400" />
                          <span>Message</span>
                        </button>

                        {/* Pro Plan Grant / Revoke Quick Toggle */}
                        {isPro ? (
                          <button
                            onClick={() => handleRevokePro(u)}
                            className="px-2.5 py-1.5 rounded-lg bg-rose-950/70 hover:bg-rose-900 text-rose-300 border border-rose-800 text-xs font-bold flex items-center gap-1 transition-colors cursor-pointer"
                            title="Revoke Pro Access Immediately"
                          >
                            <X className="w-3.5 h-3.5 text-rose-400" />
                            <span>Revoke Pro</span>
                          </button>
                        ) : (
                          <button
                            onClick={() => handleGrantPro(u, 1)}
                            className="px-2.5 py-1.5 rounded-lg bg-amber-950/50 hover:bg-amber-900 text-amber-300 border border-amber-700/50 text-xs font-semibold flex items-center gap-1 transition-colors cursor-pointer"
                            title="Grant 1-Month Pro Access"
                          >
                            <Crown className="w-3.5 h-3.5 text-amber-400" />
                            <span>+Pro</span>
                          </button>
                        )}

                        {/* Inspect Details */}
                        <button
                          onClick={() => setSelectedUser(u)}
                          className="px-3 py-1.5 rounded-lg bg-cyan-600 hover:bg-cyan-500 text-white text-xs font-semibold flex items-center gap-1 shadow-md shadow-cyan-950 transition-colors cursor-pointer"
                        >
                          <span>Inspect</span>
                          <ExternalLink className="w-3 h-3" />
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}

        {/* Sticky Floating Bulk Action Bar */}
        {selectedUserIds.size > 0 && (
          <div className="fixed bottom-6 left-1/2 -translate-x-1/2 z-40 bg-slate-900/95 border border-cyan-500/50 shadow-2xl shadow-cyan-950/50 rounded-2xl px-5 py-3 flex items-center gap-3 backdrop-blur-md animate-fade-in flex-wrap justify-center">
            <span className="text-xs font-bold text-cyan-300 flex items-center gap-1.5">
              <CheckSquare className="w-4 h-4 text-cyan-400" />
              <span>{selectedUserIds.size} user(s) selected</span>
            </span>

            <div className="h-4 w-px bg-slate-700 hidden sm:block" />

            {/* Message Selected */}
            <button
              onClick={() => openMessageComposer(Array.from(selectedUserIds))}
              className="px-3.5 py-1.5 rounded-xl bg-gradient-to-r from-indigo-600 to-cyan-600 hover:from-indigo-500 hover:to-cyan-500 text-white text-xs font-bold shadow flex items-center gap-1.5 cursor-pointer"
            >
              <Send className="w-3.5 h-3.5" />
              <span>Message Selected</span>
            </button>

            {/* Bulk Grant Pro */}
            <button
              onClick={handleBulkGrantPro}
              className="px-3 py-1.5 rounded-xl bg-amber-900/70 hover:bg-amber-800 text-amber-200 border border-amber-600/60 text-xs font-semibold flex items-center gap-1.5 cursor-pointer"
            >
              <Crown className="w-3.5 h-3.5 text-amber-400" />
              <span>Grant 1-Mo Pro</span>
            </button>

            {/* Bulk Revoke Pro */}
            <button
              onClick={handleBulkRevokePro}
              className="px-3 py-1.5 rounded-xl bg-rose-950/80 hover:bg-rose-900 text-rose-300 border border-rose-800 text-xs font-bold flex items-center gap-1.5 cursor-pointer"
            >
              <X className="w-3.5 h-3.5 text-rose-400" />
              <span>Revoke Pro</span>
            </button>

            {/* Clear Selection */}
            <button
              onClick={() => setSelectedUserIds(new Set())}
              className="px-2.5 py-1.5 rounded-xl text-slate-400 hover:text-white text-xs font-medium cursor-pointer"
            >
              Clear
            </button>
          </div>
        )}

        {/* User Details Modal */}
        {selectedUser && (
          <UserDetailsModal
            user={selectedUser}
            isOpen={Boolean(selectedUser)}
            onClose={() => setSelectedUser(null)}
            onUserUpdated={() => refreshData(true)}
          />
        )}

        {/* Direct Targeted Push Notification Composer Modal */}
        {isComposerOpen && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs animate-fade-in">
            <div className="w-full max-w-lg bg-slate-900 border border-slate-800 rounded-2xl shadow-2xl p-6 space-y-4">
              <div className="flex items-center justify-between border-b border-slate-800 pb-3">
                <div className="flex items-center gap-2">
                  <div className="w-8 h-8 rounded-lg bg-indigo-600/30 text-indigo-300 flex items-center justify-center">
                    <Send className="w-4 h-4" />
                  </div>
                  <div>
                    <h3 className="font-bold text-white text-sm">Compose Push Notification</h3>
                    <p className="text-xs text-slate-400">
                      Targeting {composerRecipients.length} selected recipient(s)
                    </p>
                  </div>
                </div>
                <button
                  onClick={() => setIsComposerOpen(false)}
                  className="p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              <form onSubmit={handleSendComposerNotification} className="space-y-4">
                <div>
                  <label className="text-xs font-bold text-slate-300 uppercase tracking-wider block mb-1">
                    Notification Title (English/Hinglish)
                  </label>
                  <input
                    type="text"
                    required
                    value={composerTitle}
                    onChange={(e) => setComposerTitle(e.target.value)}
                    placeholder="e.g. Your documents are safe with Zenvora 🛡️"
                    className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-sm text-white focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <div>
                  <label className="text-xs font-bold text-slate-300 uppercase tracking-wider block mb-1">
                    Message Body (supports &#123;&#123;name&#125;&#125;)
                  </label>
                  <textarea
                    rows={3}
                    required
                    value={composerBody}
                    onChange={(e) => setComposerBody(e.target.value)}
                    placeholder="e.g. Hey {{name}}, don't forget to organize your documents today!"
                    className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-xl text-xs text-slate-200 focus:outline-none focus:border-cyan-500 resize-none leading-relaxed"
                  />
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="text-xs font-semibold text-slate-400 block mb-1">Button Text</label>
                    <input
                      type="text"
                      value={composerButton}
                      onChange={(e) => setComposerButton(e.target.value)}
                      placeholder="Open Zenvora"
                      className="w-full px-3 py-1.5 bg-slate-950 border border-slate-800 rounded-xl text-xs text-white focus:outline-none focus:border-cyan-500"
                    />
                  </div>
                  <div>
                    <label className="text-xs font-semibold text-slate-400 block mb-1">Target Deep Link</label>
                    <input
                      type="text"
                      value={composerUrl}
                      onChange={(e) => setComposerUrl(e.target.value)}
                      placeholder="zenvora://home"
                      className="w-full px-3 py-1.5 bg-slate-950 border border-slate-800 rounded-xl text-xs text-white focus:outline-none focus:border-cyan-500"
                    />
                  </div>
                </div>

                {/* Dispatch Mode: Immediate vs Scheduled */}
                <div className="p-3 rounded-xl bg-slate-950 border border-slate-800 space-y-2">
                  <div className="flex items-center justify-between text-xs font-semibold text-slate-300">
                    <span>Dispatch Timing:</span>
                    <div className="flex items-center gap-3">
                      <label className="flex items-center gap-1.5 cursor-pointer">
                        <input
                          type="radio"
                          name="timing"
                          checked={!isScheduledMode}
                          onChange={() => setIsScheduledMode(false)}
                          className="accent-cyan-500"
                        />
                        <span>Send Now</span>
                      </label>
                      <label className="flex items-center gap-1.5 cursor-pointer">
                        <input
                          type="radio"
                          name="timing"
                          checked={isScheduledMode}
                          onChange={() => {
                            setIsScheduledMode(true);
                            if (!scheduleDateTime) {
                              const tmrw = new Date();
                              tmrw.setDate(tmrw.getDate() + 1);
                              tmrw.setHours(10, 0, 0, 0);
                              setScheduleDateTime(tmrw.toISOString().slice(0, 16));
                            }
                          }}
                          className="accent-indigo-500"
                        />
                        <span>Schedule</span>
                      </label>
                    </div>
                  </div>

                  {isScheduledMode && (
                    <div className="pt-2 border-t border-slate-800 space-y-1 animate-fade-in">
                      <label className="text-[11px] text-slate-400 block">Select Date & Time:</label>
                      <input
                        type="datetime-local"
                        required
                        value={scheduleDateTime}
                        onChange={(e) => setScheduleDateTime(e.target.value)}
                        className="w-full px-3 py-2 bg-slate-900 border border-slate-700 rounded-lg text-white text-xs focus:outline-none focus:border-indigo-500"
                      />
                    </div>
                  )}
                </div>

                <div className="flex items-center justify-end gap-2 pt-2 border-t border-slate-800">
                  <button
                    type="button"
                    onClick={() => setIsComposerOpen(false)}
                    className="px-4 py-2 rounded-xl text-slate-400 hover:text-white text-xs font-semibold"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    disabled={isSendingMessage}
                    className="px-5 py-2.5 rounded-xl bg-gradient-to-r from-indigo-600 to-cyan-600 hover:from-indigo-500 hover:to-cyan-500 disabled:opacity-50 text-white font-bold text-xs shadow-lg shadow-indigo-950 flex items-center gap-2 cursor-pointer"
                  >
                    {isSendingMessage ? (
                      <>
                        <RefreshCw className="w-4 h-4 animate-spin" />
                        <span>Processing...</span>
                      </>
                    ) : isScheduledMode ? (
                      <>
                        <Calendar className="w-4 h-4" />
                        <span>Schedule Push</span>
                      </>
                    ) : (
                      <>
                        <Send className="w-4 h-4" />
                        <span>Send Now</span>
                      </>
                    )}
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
}
