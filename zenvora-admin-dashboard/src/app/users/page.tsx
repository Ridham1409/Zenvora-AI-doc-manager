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
} from "lucide-react";
import { useAuth } from "../../lib/auth/auth-context";
import {
  UserTelemetryItem,
  UsersSummary,
  getCachedUsers,
  loadUserTelemetry,
  subscribeUserTelemetry,
  updateUserRemoteControls,
  getSubscriptionTimeRemaining,
} from "../../lib/services/user-telemetry-store";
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
  | "rate_pending"
  | "pro_active"
  | "pro_expiring"
  | "stuck_step1"
  | "stuck_step2"
  | "stuck_step3"
  | "referrers"
  | "low_credits"
  | "high_ai"
  | "inactive";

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

  // Check URL params for filter=rate_pending
  useEffect(() => {
    if (typeof window !== "undefined") {
      const params = new URLSearchParams(window.location.search);
      const f = params.get("filter");
      if (f === "rate_pending") setFunnelFilter("rate_pending");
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

  // One-click 1-second actions
  const handleToggleAds = async (user: UserTelemetryItem) => {
    const nextVal = !user.adsDisabled;
    await updateUserRemoteControls(user.uid, { adsDisabled: nextVal });
    setActionFeedback(nextVal ? `🚫 Ads disabled for ${user.name}` : `✅ Ads enabled for ${user.name}`);
    setTimeout(() => setActionFeedback(null), 3000);
  };

  const handleGrantCredits = async (user: UserTelemetryItem, amount = 5) => {
    const nextVal = (user.aiCreditsRemaining || 0) + amount;
    await updateUserRemoteControls(user.uid, { aiCreditsRemaining: nextVal });
    setActionFeedback(`⚡ +${amount} credits granted to ${user.name}!`);
    setTimeout(() => setActionFeedback(null), 3000);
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

  // Funnel counts
  const countRatePending = useMemo(() => users.filter((u) => u.questRateUsStatus === "PENDING_REVIEW").length, [users]);
  const countStuckStep1 = useMemo(() => users.filter((u) => !u.hasNotificationPermission && !u.questNotificationClaimed).length, [users]);
  const countStuckStep2 = useMemo(() => users.filter((u) => !u.isDefaultPdfViewer && !u.questDefaultPdfClaimed).length, [users]);
  const countStuckStep3 = useMemo(() => users.filter((u) => !u.questRateUsClaimed && u.questRateUsStatus !== "PENDING_REVIEW").length, [users]);
  const countProUsers = useMemo(() => users.filter((u) => (u.subscriptionTier && u.subscriptionTier !== "free") || u.isPremium).length, [users]);
  const countExpiringPro = useMemo(() => {
    const now = Date.now();
    return users.filter((u) => {
      const tier = u.subscriptionTier || (u.isPremium ? "pro_monthly" : "free");
      if (tier === "free" || tier === "pro_lifetime") return false;
      const exp = u.subscriptionExpiresAt || 0;
      return (exp > now && exp - now <= 7 * 24 * 3600 * 1000) || (exp > 0 && exp <= now);
    }).length;
  }, [users]);
  const countReferrers = useMemo(() => users.filter((u) => (u.totalReferralsCount || 0) > 0).length, [users]);
  const countLowCredits = useMemo(() => users.filter((u) => (u.aiCreditsRemaining ?? 1) <= 0).length, [users]);
  const countHighAi = useMemo(() => users.filter((u) => (u.zenAiQuestionsCount || 0) >= 5).length, [users]);
  const countInactive = useMemo(() => {
    const threeDaysAgo = Date.now() - 3 * 24 * 60 * 60 * 1000;
    return users.filter((u) => u.lastActiveAt < threeDaysAgo).length;
  }, [users]);

  // Filtering
  const filteredUsers = useMemo(() => {
    const q = searchQuery.toLowerCase().trim();
    const threeDaysAgo = Date.now() - 3 * 24 * 60 * 60 * 1000;

    return users.filter((u) => {
      // Search
      if (q) {
        const matchesName = u.name.toLowerCase().includes(q);
        const matchesEmail = u.email.toLowerCase().includes(q);
        const matchesPhone = (u.phoneNumber || "").includes(q);
        const matchesUid = u.uid.toLowerCase().includes(q);
        const matchesDevice = (u.deviceModel || "").toLowerCase().includes(q);
        if (!matchesName && !matchesEmail && !matchesPhone && !matchesUid && !matchesDevice) {
          return false;
        }
      }

      // Funnel Tab Filter
      if (funnelFilter === "rate_pending") return u.questRateUsStatus === "PENDING_REVIEW";
      if (funnelFilter === "pro_active") return (u.subscriptionTier && u.subscriptionTier !== "free") || u.isPremium;
      if (funnelFilter === "pro_expiring") {
        const exp = u.subscriptionExpiresAt || 0;
        const now = Date.now();
        return (exp > now && exp - now <= 7 * 24 * 3600 * 1000) || (exp > 0 && exp <= now);
      }
      if (funnelFilter === "stuck_step1") return !u.hasNotificationPermission && !u.questNotificationClaimed;
      if (funnelFilter === "stuck_step2") return !u.isDefaultPdfViewer && !u.questDefaultPdfClaimed;
      if (funnelFilter === "stuck_step3") return !u.questRateUsClaimed && u.questRateUsStatus !== "PENDING_REVIEW";
      if (funnelFilter === "referrers") return (u.totalReferralsCount || 0) > 0;
      if (funnelFilter === "low_credits") return (u.aiCreditsRemaining ?? 1) <= 0;
      if (funnelFilter === "high_ai") return (u.zenAiQuestionsCount || 0) >= 5;
      if (funnelFilter === "inactive") return u.lastActiveAt < threeDaysAgo;

      return true;
    });
  }, [users, searchQuery, funnelFilter]);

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

  return (
    <DashboardLayout title="All Users Directory" subtitle="Telemetry & Remote Actions">
      <div className="space-y-6">
        {/* Top Header */}
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 pb-2 border-b border-slate-800/80">
          <div>
            <div className="flex items-center gap-2">
              <span className="text-xs font-semibold text-cyan-400 tracking-wider uppercase">
                User Telemetry & Management
              </span>
            </div>
            <h1 className="text-2xl font-extrabold text-white tracking-tight mt-1">
              All Users Intelligence Directory
            </h1>
            <p className="text-xs text-slate-400 mt-0.5">
              Inspect user quest progress, manage remote ads suppression, approve app store reviews, and adjust AI credits.
            </p>
          </div>

          <div className="flex items-center gap-3">
            {actionFeedback && (
              <span className="px-3 py-1 rounded bg-emerald-950 text-emerald-300 border border-emerald-800 text-xs font-semibold animate-pulse">
                {actionFeedback}
              </span>
            )}
            <Button
              variant="secondary"
              size="sm"
              onClick={() => refreshData(true)}
              disabled={loading}
              className="flex items-center gap-2"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin text-cyan-400" : ""}`} />
              <span>Refresh</span>
            </Button>
          </div>
        </div>

        {/* Quest Funnel & Filter Tabs */}
        <div className="flex items-center gap-2 overflow-x-auto pb-2 scrollbar-none">
          <button
            onClick={() => setFunnelFilter("all")}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "all"
                ? "bg-cyan-600 text-white shadow-md shadow-cyan-900/30"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <Users className="w-3.5 h-3.5" />
            <span>All Users ({users.length})</span>
          </button>

          {countRatePending > 0 && (
            <button
              onClick={() => setFunnelFilter("rate_pending")}
              className={`px-3 py-1.5 rounded-lg text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 animate-pulse ${
                funnelFilter === "rate_pending"
                  ? "bg-amber-500 text-slate-950 shadow-md shadow-amber-900/40"
                  : "bg-amber-950/40 text-amber-300 border border-amber-500/50 hover:bg-amber-900/40"
              }`}
            >
              <Star className="w-3.5 h-3.5 fill-current" />
              <span>⭐ Pending Reviews ({countRatePending})</span>
            </button>
          )}

          {countProUsers > 0 && (
            <button
              onClick={() => setFunnelFilter("pro_active")}
              className={`px-3 py-1.5 rounded-lg text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
                funnelFilter === "pro_active"
                  ? "bg-purple-600 text-white shadow-md shadow-purple-900/40"
                  : "bg-purple-950/40 text-purple-300 border border-purple-500/50 hover:bg-purple-900/40"
              }`}
            >
              <Crown className="w-3.5 h-3.5" />
              <span>👑 Pro Users ({countProUsers})</span>
            </button>
          )}

          {countExpiringPro > 0 && (
            <button
              onClick={() => setFunnelFilter("pro_expiring")}
              className={`px-3 py-1.5 rounded-lg text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 animate-pulse ${
                funnelFilter === "pro_expiring"
                  ? "bg-amber-600 text-white shadow-md shadow-amber-900/40"
                  : "bg-amber-950/40 text-amber-300 border border-amber-500/50 hover:bg-amber-900/40"
              }`}
            >
              <Crown className="w-3.5 h-3.5" />
              <span>⏳ Expiring Pro ({countExpiringPro})</span>
            </button>
          )}

          <button
            onClick={() => setFunnelFilter("stuck_step1")}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "stuck_step1"
                ? "bg-blue-600 text-white shadow-md shadow-blue-900/30"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <Bell className="w-3.5 h-3.5" />
            <span>Stuck Step 1: Notif ({countStuckStep1})</span>
          </button>

          <button
            onClick={() => setFunnelFilter("stuck_step2")}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "stuck_step2"
                ? "bg-amber-600 text-white shadow-md shadow-amber-900/30"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <FileText className="w-3.5 h-3.5" />
            <span>Stuck Step 2: Default PDF ({countStuckStep2})</span>
          </button>

          <button
            onClick={() => setFunnelFilter("stuck_step3")}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "stuck_step3"
                ? "bg-pink-600 text-white shadow-md shadow-pink-900/30"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <Star className="w-3.5 h-3.5" />
            <span>Stuck Step 3: Rate Us ({countStuckStep3})</span>
          </button>

          <button
            onClick={() => setFunnelFilter("referrers")}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "referrers"
                ? "bg-emerald-600 text-white shadow-md shadow-emerald-900/30"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <Gift className="w-3.5 h-3.5" />
            <span>Referrers ({countReferrers})</span>
          </button>

          <button
            onClick={() => setFunnelFilter("high_ai")}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "high_ai"
                ? "bg-violet-600 text-white shadow-md shadow-violet-900/30"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <Sparkles className="w-3.5 h-3.5" />
            <span>AI Power Users ({countHighAi})</span>
          </button>

          <button
            onClick={() => setFunnelFilter("low_credits")}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "low_credits"
                ? "bg-red-600 text-white shadow-md shadow-red-900/30"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <Zap className="w-3.5 h-3.5" />
            <span>Zero Credits ({countLowCredits})</span>
          </button>

          <button
            onClick={() => setFunnelFilter("inactive")}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              funnelFilter === "inactive"
                ? "bg-slate-700 text-white"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <Clock className="w-3.5 h-3.5" />
            <span>Inactive &gt; 3d ({countInactive})</span>
          </button>
        </div>

        {/* Search & Sort Bar */}
        <div className="flex flex-col sm:flex-row items-center justify-between gap-3">
          <div className="relative w-full sm:w-96">
            <Search className="w-4 h-4 text-slate-500 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              placeholder="Search user by name, email, phone, device, or UID..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="w-full pl-9 pr-4 py-2 rounded-xl bg-slate-950 border border-slate-800 text-white placeholder-slate-500 text-xs focus:outline-none focus:border-cyan-500 transition-colors"
            />
            {searchQuery && (
              <button
                onClick={() => setSearchQuery("")}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-500 hover:text-slate-300"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          <div className="flex items-center gap-2 self-end sm:self-auto text-xs">
            <span className="text-slate-500 flex items-center gap-1">
              <ArrowUpDown className="w-3.5 h-3.5" /> Sort:
            </span>
            <select
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value as SortOption)}
              className="px-2.5 py-1.5 rounded-lg bg-slate-900 border border-slate-700 text-white text-xs focus:outline-none focus:border-cyan-500"
            >
              <option value="lastActive">Recently Active</option>
              <option value="activeTime">Screen Time</option>
              <option value="credits">AI Credits Balance</option>
              <option value="docsCount">Total Documents</option>
              <option value="name">Alphabetical (A-Z)</option>
            </select>
          </div>
        </div>

        {/* Users Table / Directory Cards */}
        {sortedUsers.length === 0 ? (
          <div className="py-16 text-center rounded-2xl bg-slate-950 border border-slate-800">
            <Users className="w-10 h-10 text-slate-600 mx-auto mb-3" />
            <h3 className="text-base font-bold text-white">No Users Found</h3>
            <p className="text-xs text-slate-400 mt-1">
              No registered user matches the search query or selected funnel filter.
            </p>
          </div>
        ) : (
          <div className="space-y-3">
            {sortedUsers.map((u) => {
              const isReviewPending = u.questRateUsStatus === "PENDING_REVIEW";

              return (
                <div
                  key={u.uid}
                  className={`p-4 rounded-xl border transition-all ${
                    isReviewPending
                      ? "bg-slate-950 border-amber-500/50 shadow-lg shadow-amber-950/20"
                      : "bg-slate-950 border-slate-800/80 hover:border-slate-700"
                  }`}
                >
                  <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                    {/* User Profile & Device */}
                    <div className="flex items-start gap-3.5">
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
                          {u.adsDisabled && (
                            <span className="px-1.5 py-0.5 rounded bg-amber-500/20 text-amber-300 border border-amber-500/30 text-[9px] font-bold">
                              VIP (Ad-Free)
                            </span>
                          )}
                          {isReviewPending && (
                            <span className="px-1.5 py-0.5 rounded bg-amber-500/30 text-amber-200 border border-amber-500/60 text-[9px] font-bold animate-pulse">
                              ⏳ In Review
                            </span>
                          )}
                          {(() => {
                            const isPro = (u.subscriptionTier && u.subscriptionTier !== "free") || u.isPremium;
                            if (!isPro) return null;
                            const sub = getSubscriptionTimeRemaining(u.subscriptionExpiresAt, u.subscriptionTier);
                            return (
                              <span className={`px-2 py-0.5 rounded text-[9px] font-bold border flex items-center gap-1 ${
                                sub.isExpired
                                  ? "bg-rose-950/70 text-rose-300 border-rose-800"
                                  : sub.isExpiringSoon
                                  ? "bg-amber-950/70 text-amber-300 border-amber-600 animate-pulse"
                                  : "bg-purple-950/70 text-purple-300 border-purple-600"
                              }`}>
                                <Crown className="w-2.5 h-2.5 text-purple-400" />
                                <span>{sub.text}</span>
                              </span>
                            );
                          })()}
                          <span className="text-[10px] text-slate-500 font-mono">
                            {formatTimeAgo(u.lastActiveAt)}
                          </span>
                        </div>

                        <div className="flex items-center gap-3 text-xs text-slate-400 flex-wrap">
                          {u.email && <span>{u.email}</span>}
                          {u.phoneNumber && (
                            <span className="text-cyan-400 font-mono">{u.phoneNumber}</span>
                          )}
                          <span className="text-slate-500">
                            {u.deviceModel} • {u.androidVersion} • v{u.appVersion}
                          </span>
                        </div>

                        {/* Quest Funnel Status Pills */}
                        <div className="flex items-center gap-1.5 pt-1 flex-wrap">
                          {/* Step 1 Notif */}
                          <span
                            className={`px-2 py-0.5 rounded text-[10px] font-mono font-semibold border flex items-center gap-1 ${
                              u.questNotificationClaimed
                                ? "bg-emerald-950/40 text-emerald-400 border-emerald-800/60"
                                : u.hasNotificationPermission
                                ? "bg-blue-950/40 text-blue-400 border-blue-800/60"
                                : "bg-slate-900 text-slate-500 border-slate-800"
                            }`}
                            title="Step 1: Notifications"
                          >
                            <Bell className="w-3 h-3" />
                            {u.questNotificationClaimed ? "Notif Claimed" : u.hasNotificationPermission ? "Notif Allowed" : "Notif Stuck"}
                          </span>

                          {/* Step 2 Default PDF */}
                          <span
                            className={`px-2 py-0.5 rounded text-[10px] font-mono font-semibold border flex items-center gap-1 ${
                              u.questDefaultPdfClaimed
                                ? "bg-emerald-950/40 text-emerald-400 border-emerald-800/60"
                                : u.isDefaultPdfViewer
                                ? "bg-amber-950/40 text-amber-400 border-amber-800/60"
                                : "bg-slate-900 text-slate-500 border-slate-800"
                            }`}
                            title="Step 2: Default PDF Viewer"
                          >
                            <FileText className="w-3 h-3" />
                            {u.questDefaultPdfClaimed ? "Def PDF Claimed" : u.isDefaultPdfViewer ? "Def PDF Set" : "PDF Stuck"}
                          </span>

                          {/* Step 3 Rate Us */}
                          <span
                            className={`px-2 py-0.5 rounded text-[10px] font-mono font-semibold border flex items-center gap-1 ${
                              u.questRateUsClaimed
                                ? "bg-emerald-950/40 text-emerald-400 border-emerald-800/60"
                                : isReviewPending
                                ? "bg-amber-950/60 text-amber-300 border-amber-500/60 animate-pulse"
                                : "bg-slate-900 text-slate-500 border-slate-800"
                            }`}
                            title="Step 3: Play Store Rate Us"
                          >
                            <Star className="w-3 h-3" />
                            {u.questRateUsClaimed ? "Rate Claimed (+3)" : isReviewPending ? "Review Pending" : "Not Rated"}
                          </span>

                          {/* Step 4 Referral */}
                          {(u.totalReferralsCount || 0) > 0 && (
                            <span className="px-2 py-0.5 rounded bg-emerald-950/40 text-emerald-300 border border-emerald-800/60 text-[10px] font-mono font-semibold flex items-center gap-1">
                              <Gift className="w-3 h-3" />
                              {u.totalReferralsCount} Referrals
                            </span>
                          )}
                        </div>
                      </div>
                    </div>

                    {/* Metrics & Remote Action Controls */}
                    <div className="flex items-center gap-3 flex-wrap lg:flex-nowrap justify-between lg:justify-end">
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
                          <div className="text-[10px] text-slate-500">Docs / Storage</div>
                          <div className="font-medium text-white font-mono">
                            {u.totalDocumentsCount} ({formatBytes(u.storageUsedBytes)})
                          </div>
                        </div>
                      </div>

                      {/* 1-Click Action Buttons */}
                      <div className="flex items-center gap-2">
                        {/* Approve Review Button if Pending */}
                        {isReviewPending && (
                          <button
                            onClick={() => handleApproveReview(u)}
                            className="px-2.5 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-semibold flex items-center gap-1 shadow-md shadow-emerald-950 transition-colors"
                            title="Verify and Approve Review"
                          >
                            <Check className="w-3.5 h-3.5" />
                            <span>Approve (+3)</span>
                          </button>
                        )}

                        {/* Ads Toggle Button */}
                        <button
                          onClick={() => handleToggleAds(u)}
                          className={`px-2.5 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-colors border ${
                            u.adsDisabled
                              ? "bg-amber-950/40 text-amber-300 border-amber-800/60 hover:bg-amber-900/40"
                              : "bg-slate-900 text-slate-300 border-slate-700 hover:bg-slate-800"
                          }`}
                          title={u.adsDisabled ? "Ads are OFF. Click to turn ON." : "Ads are ON. Click to turn OFF."}
                        >
                          {u.adsDisabled ? (
                            <>
                              <BellOff className="w-3.5 h-3.5 text-amber-400" />
                              <span>Ads: OFF</span>
                            </>
                          ) : (
                            <>
                              <Bell className="w-3.5 h-3.5 text-emerald-400" />
                              <span>Ads: ON</span>
                            </>
                          )}
                        </button>

                        {/* Quick +5 Credits Button */}
                        <button
                          onClick={() => handleGrantCredits(u, 5)}
                          className="px-2 py-1.5 rounded-lg bg-violet-950/50 hover:bg-violet-900/50 text-violet-300 border border-violet-800/60 text-xs font-bold font-mono transition-colors"
                          title="Grant +5 Free AI Credits"
                        >
                          +5 AI
                        </button>

                        {/* View Full Profile */}
                        <button
                          onClick={() => setSelectedUser(u)}
                          className="p-1.5 rounded-lg bg-cyan-600/20 hover:bg-cyan-600/30 text-cyan-300 border border-cyan-500/40 transition-colors"
                          title="View Full Profile & Send Message"
                        >
                          <ExternalLink className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* User Details Modal */}
      <UserDetailsModal
        user={selectedUser}
        isOpen={Boolean(selectedUser)}
        onClose={() => setSelectedUser(null)}
        onUserUpdated={() => refreshData(true)}
      />
    </DashboardLayout>
  );
}
