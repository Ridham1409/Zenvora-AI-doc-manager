"use client";

import React, { useState, useEffect, useMemo } from "react";
import { DashboardLayout } from "../../components/layout/DashboardLayout";
import {
  Bell,
  Send,
  Users,
  UserCheck,
  Clock,
  Sparkles,
  AlertCircle,
  CheckCircle2,
  Search,
  FileText,
  BellOff,
  Star,
  Crown,
  ExternalLink,
  Link2,
  Check,
  Smartphone,
  RefreshCw,
  HelpCircle,
  ChevronRight,
  Shield,
  Zap,
} from "lucide-react";
import { Button } from "../../components/ui/Button";
import {
  UserTelemetryItem,
  getCachedUsers,
  loadUserTelemetry,
  subscribeUserTelemetry,
  getSubscriptionTimeRemaining,
} from "../../lib/services/user-telemetry-store";

interface DispatchHistoryItem {
  id: string;
  title: string;
  targetType: string;
  sentCount: number;
  timestamp: number;
  status: "success" | "partial" | "error";
}

export default function NotificationsPage() {
  const [targetType, setTargetType] = useState<
    "all" | "inactive" | "not_default_pdf" | "no_permission" | "rate_us_pending" | "expiring_pro" | "specific"
  >("all");

  const [title, setTitle] = useState("Your documents are safe with Zenvora 🛡️");
  const [body, setBody] = useState("Hey {{name}}, don't forget to organize your latest receipts and documents today!");
  const [buttonText, setButtonText] = useState("⚡ Open Zenvora");
  const [targetUrl, setTargetUrl] = useState("zenvora://home");
  const [actionType, setActionType] = useState<"general" | "reminder" | "security" | "update">("reminder");
  const [useUserNameTemplate, setUseUserNameTemplate] = useState(true);

  const [users, setUsers] = useState<UserTelemetryItem[]>([]);
  const [selectedUserIds, setSelectedUserIds] = useState<string[]>([]);
  const [searchUserQuery, setSearchUserQuery] = useState("");
  const [userListFilter, setUserListFilter] = useState<"all" | "not_default_pdf" | "no_permission" | "rate_pending" | "pro">("all");
  const [isLoadingUsers, setIsLoadingUsers] = useState(false);
  const [isSending, setIsSending] = useState(false);
  const [resultMessage, setResultMessage] = useState<{ type: "success" | "error"; text: string; details?: string } | null>(null);
  const [showConfigHelp, setShowConfigHelp] = useState(false);
  const [history, setHistory] = useState<DispatchHistoryItem[]>([]);

  // Load telemetry users and real-time subscription
  useEffect(() => {
    const cached = getCachedUsers();
    if (cached.users && cached.users.length > 0) {
      setUsers(cached.users);
    } else {
      setIsLoadingUsers(true);
      loadUserTelemetry().then((res) => {
        setUsers(res.users);
        setIsLoadingUsers(false);
      });
    }

    const unsubscribe = subscribeUserTelemetry((list) => {
      setUsers(list);
      setIsLoadingUsers(false);
    });

    // Parse URL params for pre-selected user or target
    if (typeof window !== "undefined") {
      const params = new URLSearchParams(window.location.search);
      const target = params.get("target");
      const selected = params.get("selected")?.split(",").filter(Boolean);
      if (selected && selected.length > 0) {
        setTargetType("specific");
        setSelectedUserIds(selected);
      } else if (target && ["all", "inactive", "not_default_pdf", "no_permission", "rate_us_pending", "expiring_pro", "specific"].includes(target)) {
        setTargetType(target as any);
      }
    }

    return () => unsubscribe();
  }, []);

  // Filtered segments
  const notDefaultPdfUsers = useMemo(() => users.filter((u) => !u.isDefaultPdfViewer && !u.questDefaultPdfClaimed), [users]);
  const noPermissionUsers = useMemo(() => users.filter((u) => !u.hasNotificationPermission && !u.questNotificationClaimed), [users]);
  const ratePendingUsers = useMemo(() => users.filter((u) => u.questRateUsStatus === "PENDING_REVIEW"), [users]);

  const expiringProUsers = useMemo(() => {
    const now = Date.now();
    return users.filter((u) => {
      const tier = u.subscriptionTier || (u.isPremium ? "pro_monthly" : "free");
      if (tier === "free") return false;
      const exp = u.subscriptionExpiresAt || 0;
      if (tier === "pro_lifetime") return false;
      return (exp > now && exp - now <= 7 * 24 * 3600 * 1000) || (exp > 0 && exp <= now);
    });
  }, [users]);

  const inactiveUsers = useMemo(() => {
    const now = Date.now();
    const sevenDaysMs = 7 * 24 * 60 * 60 * 1000;
    return users.filter((u) => u.lastActiveAt && now - u.lastActiveAt >= sevenDaysMs);
  }, [users]);

  // Target audience count calculation
  const targetReach = useMemo(() => {
    let list: UserTelemetryItem[] = [];
    if (targetType === "all") list = users;
    else if (targetType === "inactive") list = inactiveUsers;
    else if (targetType === "not_default_pdf") list = notDefaultPdfUsers;
    else if (targetType === "no_permission") list = noPermissionUsers;
    else if (targetType === "rate_us_pending") list = ratePendingUsers;
    else if (targetType === "expiring_pro") list = expiringProUsers;
    else if (targetType === "specific") list = users.filter((u) => selectedUserIds.includes(u.uid));

    const totalCount = list.length;
    const tokenReadyCount = list.filter((u) => Boolean(u.fcmToken)).length;
    return { totalCount, tokenReadyCount };
  }, [targetType, users, inactiveUsers, notDefaultPdfUsers, noPermissionUsers, ratePendingUsers, expiringProUsers, selectedUserIds]);

  const applyPresetTemplate = (type: "default_pdf" | "permission" | "security" | "ai_feature" | "rate_us" | "pro_renewal") => {
    if (type === "default_pdf") {
      setTitle("⚡ Set Zenvora as Default PDF Viewer");
      setBody("Hey {{name}}, make Zenvora your default PDF reader to open docs instantly and claim +2 Free AI Credits!");
      setButtonText("📄 Set as Default");
      setTargetUrl("zenvora://settings/default_pdf");
      setActionType("update");
      setTargetType("not_default_pdf");
    } else if (type === "permission") {
      setTitle("🔔 Stay updated with Zenvora");
      setBody("Hey {{name}}, enable notifications so you never miss important document updates and claim +1 Free Credit!");
      setButtonText("🔔 Enable Alerts");
      setTargetUrl("zenvora://settings/notifications");
      setActionType("reminder");
      setTargetType("no_permission");
    } else if (type === "rate_us") {
      setTitle("⭐ Your opinion matters to us!");
      setBody("Hey {{name}}, rate Zenvora on Google Play to help us grow and unlock +3 Free AI Credits!");
      setButtonText("⭐ Rate on Play Store");
      setTargetUrl("zenvora://rate_us");
      setActionType("reminder");
    } else if (type === "pro_renewal") {
      setTitle("👑 Keep Your Zenvora Pro Benefits");
      setBody("Hey {{name}}, your Zenvora Pro access is ending soon! Renew today for unlimited Zen AI and zero ads.");
      setButtonText("👑 Renew Zenvora Pro");
      setTargetUrl("zenvora://subscription");
      setActionType("update");
      setTargetType("expiring_pro");
    } else if (type === "ai_feature") {
      setTitle("🤖 Read & Chat with Your PDFs using AI");
      setBody("Hey {{name}}, you can now ask questions, summarize pages, and extract data from any document with Zen AI!");
      setButtonText("⚡ Try Zen AI");
      setTargetUrl("zenvora://ai");
      setActionType("update");
    } else {
      setTitle("🛡️ Keep your documents organized");
      setBody("Hey {{name}}, don't forget to organize and encrypt your latest receipts and documents in Zenvora today!");
      setButtonText("📂 Open Vault");
      setTargetUrl("zenvora://vault");
      setActionType("security");
    }
  };

  const insertNameTag = () => {
    setBody((prev) => (prev.includes("{{name}}") ? prev : `Hey {{name}}, ${prev}`));
  };

  const handleSend = async () => {
    if (!title.trim() || !body.trim()) {
      setResultMessage({ type: "error", text: "Please enter both Notification Title and Message Body." });
      return;
    }

    if (targetType === "specific" && selectedUserIds.length === 0) {
      setResultMessage({ type: "error", text: "Please select at least one specific user from the list below." });
      return;
    }

    setIsSending(true);
    setResultMessage(null);
    setShowConfigHelp(false);

    try {
      const res = await fetch("/api/notifications/send", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          targetType,
          targetUserIds: selectedUserIds,
          title: title.trim(),
          body: body.trim(),
          buttonText: buttonText.trim() || undefined,
          targetUrl: targetUrl.trim() || undefined,
          useUserNameTemplate,
          actionType,
        }),
      });

      const data = await res.json();
      if (res.ok && data.success) {
        setResultMessage({
          type: "success",
          text: data.message || `Dispatched to ${data.sentCount || 0} user(s) successfully!`,
        });
        setHistory((prev) => [
          {
            id: Math.random().toString(36).slice(2, 8),
            title: title.trim(),
            targetType,
            sentCount: data.sentCount || 0,
            timestamp: Date.now(),
            status: "success",
          },
          ...prev.slice(0, 4),
        ]);
      } else {
        const errorText = data.error || "Failed to dispatch notification.";
        const isPemError = errorText.includes("Invalid PEM") || errorText.includes("private key") || errorText.includes("Firebase Admin");
        setResultMessage({
          type: "error",
          text: errorText,
          details: isPemError ? "Firebase Admin private key formatting issue detected." : undefined,
        });
        if (isPemError) {
          setShowConfigHelp(true);
        }
      }
    } catch (err: any) {
      setResultMessage({
        type: "error",
        text: err.message || "Network error while sending notification.",
      });
    } finally {
      setIsSending(false);
    }
  };

  // Granular user filter
  const filteredUsers = useMemo(() => {
    let result = users;

    if (userListFilter === "not_default_pdf") {
      result = result.filter((u) => !u.isDefaultPdfViewer);
    } else if (userListFilter === "no_permission") {
      result = result.filter((u) => !u.hasNotificationPermission);
    } else if (userListFilter === "rate_pending") {
      result = result.filter((u) => u.questRateUsStatus === "PENDING_REVIEW");
    } else if (userListFilter === "pro") {
      result = result.filter((u) => (u.subscriptionTier && u.subscriptionTier !== "free") || u.isPremium);
    }

    if (searchUserQuery.trim()) {
      const q = searchUserQuery.toLowerCase().trim();
      result = result.filter(
        (u) =>
          u.name.toLowerCase().includes(q) ||
          (u.email && u.email.toLowerCase().includes(q)) ||
          (u.phoneNumber && u.phoneNumber.includes(q))
      );
    }

    return result;
  }, [users, userListFilter, searchUserQuery]);

  const toggleUserSelection = (userId: string) => {
    setSelectedUserIds((prev) =>
      prev.includes(userId) ? prev.filter((id) => id !== userId) : [...prev, userId]
    );
  };

  const selectAllFiltered = () => {
    const filteredIds = filteredUsers.map((u) => u.uid);
    const allSelected = filteredIds.every((id) => selectedUserIds.includes(id));
    if (allSelected) {
      setSelectedUserIds((prev) => prev.filter((id) => !filteredIds.includes(id)));
    } else {
      setSelectedUserIds((prev) => Array.from(new Set([...prev, ...filteredIds])));
    }
  };

  return (
    <DashboardLayout
      title="Push Notification Command Center"
      subtitle="Smart Audience Targeting, Automated Quest Nudges & Pro Subscription Alerts"
    >
      <div className="space-y-6">
        {/* Result Message or Alert */}
        {resultMessage && (
          <div
            className={`p-4 rounded-xl flex items-start gap-3 border shadow-lg ${
              resultMessage.type === "success"
                ? "bg-emerald-950/40 border-emerald-800 text-emerald-200"
                : "bg-red-950/40 border-red-800 text-red-200"
            }`}
          >
            {resultMessage.type === "success" ? (
              <CheckCircle2 className="w-5 h-5 text-emerald-400 mt-0.5 shrink-0" />
            ) : (
              <AlertCircle className="w-5 h-5 text-red-400 mt-0.5 shrink-0" />
            )}
            <div className="flex-1">
              <div className="text-sm font-semibold">{resultMessage.text}</div>
              {resultMessage.details && (
                <div className="text-xs text-red-300/80 mt-1">{resultMessage.details}</div>
              )}
            </div>
            {showConfigHelp && (
              <button
                onClick={() => setShowConfigHelp(!showConfigHelp)}
                className="text-xs text-amber-400 underline font-semibold shrink-0"
              >
                Fix Instructions
              </button>
            )}
          </div>
        )}

        {/* Configuration Diagnostic Card if Private Key PEM issue occurs */}
        {showConfigHelp && (
          <div className="p-5 rounded-2xl bg-amber-950/30 border border-amber-600/50 text-amber-200 space-y-3">
            <div className="flex items-center gap-2 font-bold text-amber-300">
              <HelpCircle className="w-5 h-5" />
              <span>Firebase Admin Private Key — Setup Guide in Vercel</span>
            </div>
            <p className="text-xs text-amber-200/90 leading-relaxed">
              Firebase Cloud Messaging requires valid service account credentials in Vercel Environment Variables. If you see an <code>Invalid PEM</code> error, follow these simple steps:
            </p>
            <ol className="list-decimal list-inside text-xs space-y-1.5 text-amber-100/90 pl-1">
              <li>Open your <strong>Firebase Console</strong> → Project Settings → <strong>Service Accounts</strong> → Click <strong>Generate New Private Key</strong> (downloads JSON).</li>
              <li>Open your <strong>Vercel Dashboard</strong> → Zenvora Project → <strong>Settings</strong> → <strong>Environment Variables</strong>.</li>
              <li>Set <code>FIREBASE_CLIENT_EMAIL</code> = the <code>client_email</code> from your JSON file.</li>
              <li>Set <code>FIREBASE_PRIVATE_KEY</code> = copy the entire <code>private_key</code> string (including <code>-----BEGIN PRIVATE KEY-----</code> and <code>-----END PRIVATE KEY-----</code>).</li>
              <li><em>Alternative:</em> You can also paste the entire service account JSON into a single environment variable named <code>FIREBASE_SERVICE_ACCOUNT_KEY</code>.</li>
              <li>Redeploy your Vercel project to load the new credentials.</li>
            </ol>
          </div>
        )}

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Left Column (8 cols): Audience and Message Controls */}
          <div className="lg:col-span-7 space-y-6">
            {/* Step 1: Target Audience Selection */}
            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5 shadow-xl space-y-4">
              <div className="flex items-center justify-between">
                <label className="text-xs font-bold text-cyan-400 uppercase tracking-wider flex items-center gap-2">
                  <span className="w-5 h-5 rounded-full bg-cyan-950 border border-cyan-800 text-cyan-400 flex items-center justify-center text-[11px]">1</span>
                  Target Audience Segment
                </label>
                <span className="text-xs text-slate-400">
                  {targetReach.tokenReadyCount} of {targetReach.totalCount} push-ready
                </span>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-2.5">
                <button
                  type="button"
                  onClick={() => setTargetType("all")}
                  className={`p-3 rounded-xl border text-left transition-all ${
                    targetType === "all"
                      ? "bg-blue-600/20 border-blue-500 text-white shadow-md shadow-blue-500/10 ring-1 ring-blue-500"
                      : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                  }`}
                >
                  <Users className="w-4 h-4 mb-1 text-blue-400" />
                  <div className="font-semibold text-xs text-white">All Users ({users.length})</div>
                  <div className="text-[10px] text-slate-400 mt-0.5">Broadcast to entire user base</div>
                </button>

                <button
                  type="button"
                  onClick={() => setTargetType("not_default_pdf")}
                  className={`p-3 rounded-xl border text-left transition-all ${
                    targetType === "not_default_pdf"
                      ? "bg-amber-600/20 border-amber-500 text-white shadow-md shadow-amber-500/10 ring-1 ring-amber-500"
                      : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                  }`}
                >
                  <FileText className="w-4 h-4 mb-1 text-amber-400" />
                  <div className="font-semibold text-xs text-white">Not Default PDF ({notDefaultPdfUsers.length})</div>
                  <div className="text-[10px] text-slate-400 mt-0.5">Quest Step 2 stuck users (+2)</div>
                </button>

                <button
                  type="button"
                  onClick={() => setTargetType("rate_us_pending")}
                  className={`p-3 rounded-xl border text-left transition-all ${
                    targetType === "rate_us_pending"
                      ? "bg-yellow-600/20 border-yellow-500 text-white shadow-md shadow-yellow-500/10 ring-1 ring-yellow-500"
                      : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                  }`}
                >
                  <Star className="w-4 h-4 mb-1 text-yellow-400 fill-yellow-400" />
                  <div className="font-semibold text-xs text-white">Pending Reviews ({ratePendingUsers.length})</div>
                  <div className="text-[10px] text-slate-400 mt-0.5">Review submitted awaiting claim</div>
                </button>

                <button
                  type="button"
                  onClick={() => setTargetType("expiring_pro")}
                  className={`p-3 rounded-xl border text-left transition-all ${
                    targetType === "expiring_pro"
                      ? "bg-purple-600/20 border-purple-500 text-white shadow-md shadow-purple-500/10 ring-1 ring-purple-500"
                      : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                  }`}
                >
                  <Crown className="w-4 h-4 mb-1 text-purple-400" />
                  <div className="font-semibold text-xs text-white">Expiring Pro ({expiringProUsers.length})</div>
                  <div className="text-[10px] text-slate-400 mt-0.5">Expiring in &le; 7d or expired</div>
                </button>

                <button
                  type="button"
                  onClick={() => setTargetType("no_permission")}
                  className={`p-3 rounded-xl border text-left transition-all ${
                    targetType === "no_permission"
                      ? "bg-rose-600/20 border-rose-500 text-white shadow-md shadow-rose-500/10 ring-1 ring-rose-500"
                      : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                  }`}
                >
                  <BellOff className="w-4 h-4 mb-1 text-rose-400" />
                  <div className="font-semibold text-xs text-white">Alerts Blocked ({noPermissionUsers.length})</div>
                  <div className="text-[10px] text-slate-400 mt-0.5">Quest Step 1 stuck users (+1)</div>
                </button>

                <button
                  type="button"
                  onClick={() => setTargetType("inactive")}
                  className={`p-3 rounded-xl border text-left transition-all ${
                    targetType === "inactive"
                      ? "bg-slate-700 border-slate-500 text-white shadow-md shadow-slate-700/20 ring-1 ring-slate-400"
                      : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                  }`}
                >
                  <Clock className="w-4 h-4 mb-1 text-slate-300" />
                  <div className="font-semibold text-xs text-white">Inactive 7+ Days ({inactiveUsers.length})</div>
                  <div className="text-[10px] text-slate-400 mt-0.5">Re-engage slipping users</div>
                </button>
              </div>

              {/* Specific user selection toggle */}
              <div className="pt-2 border-t border-slate-800/80">
                <button
                  type="button"
                  onClick={() => setTargetType(targetType === "specific" ? "all" : "specific")}
                  className={`w-full py-2.5 px-3 rounded-xl border text-left transition-all flex items-center justify-between ${
                    targetType === "specific"
                      ? "bg-cyan-600/20 border-cyan-500 text-white ring-1 ring-cyan-500"
                      : "bg-slate-950/40 border-slate-800 text-slate-400 hover:text-slate-200"
                  }`}
                >
                  <div className="flex items-center gap-2">
                    <UserCheck className="w-4 h-4 text-cyan-400" />
                    <span className="font-semibold text-xs text-white">
                      Pick Specific Individual Users ({selectedUserIds.length} selected)
                    </span>
                  </div>
                  <ChevronRight className={`w-4 h-4 transition-transform ${targetType === "specific" ? "rotate-90 text-cyan-400" : "text-slate-500"}`} />
                </button>
              </div>

              {/* Granular User Picker when 'specific' is active */}
              {targetType === "specific" && (
                <div className="mt-3 pt-3 border-t border-slate-800 space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex flex-wrap items-center gap-1.5 text-[11px]">
                      <span className="text-slate-400 mr-1">Filter list:</span>
                      <button
                        type="button"
                        onClick={() => setUserListFilter("all")}
                        className={`px-2 py-0.5 rounded-md border ${
                          userListFilter === "all" ? "bg-slate-800 border-cyan-500 text-cyan-300 font-semibold" : "bg-slate-900 border-slate-800 text-slate-400"
                        }`}
                      >
                        All ({users.length})
                      </button>
                      <button
                        type="button"
                        onClick={() => setUserListFilter("not_default_pdf")}
                        className={`px-2 py-0.5 rounded-md border ${
                          userListFilter === "not_default_pdf" ? "bg-amber-950/60 border-amber-500 text-amber-300 font-semibold" : "bg-slate-900 border-slate-800 text-slate-400"
                        }`}
                      >
                        ❌ Not Default ({notDefaultPdfUsers.length})
                      </button>
                      <button
                        type="button"
                        onClick={() => setUserListFilter("rate_pending")}
                        className={`px-2 py-0.5 rounded-md border ${
                          userListFilter === "rate_pending" ? "bg-yellow-950/60 border-yellow-500 text-yellow-300 font-semibold" : "bg-slate-900 border-slate-800 text-slate-400"
                        }`}
                      >
                        ⭐ Review Pending ({ratePendingUsers.length})
                      </button>
                      <button
                        type="button"
                        onClick={() => setUserListFilter("pro")}
                        className={`px-2 py-0.5 rounded-md border ${
                          userListFilter === "pro" ? "bg-purple-950/60 border-purple-500 text-purple-300 font-semibold" : "bg-slate-900 border-slate-800 text-slate-400"
                        }`}
                      >
                        👑 Pro Users
                      </button>
                    </div>

                    <button
                      type="button"
                      onClick={selectAllFiltered}
                      className="text-xs text-cyan-400 hover:text-cyan-300 font-medium underline underline-offset-2"
                    >
                      Select/Deselect All Filtered ({filteredUsers.length})
                    </button>
                  </div>

                  <div className="relative">
                    <Search className="w-3.5 h-3.5 absolute left-3 top-2.5 text-slate-500" />
                    <input
                      type="text"
                      value={searchUserQuery}
                      onChange={(e) => setSearchUserQuery(e.target.value)}
                      placeholder="Search users by name, phone or email..."
                      className="w-full bg-slate-950 border border-slate-800 rounded-lg pl-9 pr-3 py-1.5 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500"
                    />
                  </div>

                  <div className="max-h-52 overflow-y-auto space-y-1.5 pr-1 border border-slate-800/80 rounded-xl p-2 bg-slate-950/60">
                    {isLoadingUsers ? (
                      <div className="text-center py-4 text-xs text-slate-500 flex items-center justify-center gap-2">
                        <RefreshCw className="w-3.5 h-3.5 animate-spin text-cyan-400" />
                        <span>Loading user directory...</span>
                      </div>
                    ) : filteredUsers.length === 0 ? (
                      <div className="text-center py-4 text-xs text-slate-500">No matching users found.</div>
                    ) : (
                      filteredUsers.map((u) => {
                        const isSelected = selectedUserIds.includes(u.uid);
                        const subRemaining = getSubscriptionTimeRemaining(u.subscriptionExpiresAt, u.subscriptionTier);
                        return (
                          <div
                            key={u.uid}
                            onClick={() => toggleUserSelection(u.uid)}
                            className={`flex items-center justify-between p-2 rounded-lg cursor-pointer transition-all border text-xs ${
                              isSelected
                                ? "bg-cyan-950/40 border-cyan-500/70 text-white shadow-sm"
                                : "bg-slate-900/40 border-slate-800/60 text-slate-300 hover:bg-slate-800/40"
                            }`}
                          >
                            <div className="flex items-center gap-2 min-w-0">
                              <div
                                className={`w-4 h-4 rounded flex items-center justify-center shrink-0 border ${
                                  isSelected ? "bg-cyan-500 border-cyan-400 text-white" : "border-slate-700 bg-slate-800"
                                }`}
                              >
                                {isSelected && <Check className="w-3 h-3 stroke-[3]" />}
                              </div>
                              <span className="font-semibold truncate">{u.name}</span>
                              {u.phoneNumber && (
                                <span className="text-[11px] text-slate-400 shrink-0 font-mono">({u.phoneNumber})</span>
                              )}
                            </div>

                            <div className="flex items-center gap-1.5 shrink-0 text-[10px]">
                              {u.subscriptionTier && u.subscriptionTier !== "free" && (
                                <span className="px-1.5 py-0.5 rounded bg-purple-950/60 text-purple-300 border border-purple-800/50 font-bold">
                                  👑 {u.subscriptionTier.replace("pro_", "")}
                                </span>
                              )}
                              {u.questRateUsStatus === "PENDING_REVIEW" && (
                                <span className="px-1.5 py-0.5 rounded bg-yellow-950/60 text-yellow-300 border border-yellow-800/50 font-bold">
                                  ⭐ In Review
                                </span>
                              )}
                              {u.fcmToken ? (
                                <span className="px-1.5 py-0.5 rounded bg-emerald-950/60 text-emerald-400 border border-emerald-800/50">
                                  🔔 Push Ready
                                </span>
                              ) : (
                                <span className="px-1.5 py-0.5 rounded bg-slate-800 text-slate-500">
                                  No Token
                                </span>
                              )}
                            </div>
                          </div>
                        );
                      })
                    )}
                  </div>
                </div>
              )}
            </div>

            {/* Step 2: Message Content & Personalization */}
            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5 shadow-xl space-y-4">
              <div className="flex items-center justify-between">
                <label className="text-xs font-bold text-cyan-400 uppercase tracking-wider flex items-center gap-2">
                  <span className="w-5 h-5 rounded-full bg-cyan-950 border border-cyan-800 text-cyan-400 flex items-center justify-center text-[11px]">2</span>
                  Message Content & Deep Link
                </label>
                <div className="flex items-center gap-3">
                  <button
                    type="button"
                    onClick={insertNameTag}
                    className="text-[11px] px-2 py-0.5 rounded bg-cyan-950 text-cyan-300 border border-cyan-800 hover:bg-cyan-900/60 transition-colors"
                  >
                    + Insert &#123;&#123;name&#125;&#125;
                  </button>
                  <label className="flex items-center gap-1.5 cursor-pointer text-xs text-slate-300">
                    <input
                      type="checkbox"
                      checked={useUserNameTemplate}
                      onChange={(e) => setUseUserNameTemplate(e.target.checked)}
                      className="rounded border-slate-700 text-cyan-500 focus:ring-0 cursor-pointer"
                    />
                    <span>Auto-replace name</span>
                  </label>
                </div>
              </div>

              {/* Quick Template Presets */}
              <div className="flex flex-wrap items-center gap-1.5 text-xs pb-1">
                <span className="text-slate-400 text-[11px] mr-1">Quick Presets:</span>
                <button
                  type="button"
                  onClick={() => applyPresetTemplate("default_pdf")}
                  className="px-2.5 py-1 rounded-lg bg-slate-800/80 hover:bg-slate-700 text-amber-300 border border-amber-500/30 text-[11px] flex items-center gap-1 transition-colors"
                >
                  <FileText className="w-3 h-3 text-amber-400" />
                  ⚡ Default PDF
                </button>
                <button
                  type="button"
                  onClick={() => applyPresetTemplate("rate_us")}
                  className="px-2.5 py-1 rounded-lg bg-slate-800/80 hover:bg-slate-700 text-yellow-300 border border-yellow-500/30 text-[11px] flex items-center gap-1 transition-colors"
                >
                  <Star className="w-3 h-3 text-yellow-400 fill-yellow-400" />
                  ⭐ Rate Us (+3)
                </button>
                <button
                  type="button"
                  onClick={() => applyPresetTemplate("pro_renewal")}
                  className="px-2.5 py-1 rounded-lg bg-slate-800/80 hover:bg-slate-700 text-purple-300 border border-purple-500/30 text-[11px] flex items-center gap-1 transition-colors"
                >
                  <Crown className="w-3 h-3 text-purple-400" />
                  👑 Pro Renewal
                </button>
                <button
                  type="button"
                  onClick={() => applyPresetTemplate("ai_feature")}
                  className="px-2.5 py-1 rounded-lg bg-slate-800/80 hover:bg-slate-700 text-cyan-300 border border-cyan-500/30 text-[11px] flex items-center gap-1 transition-colors"
                >
                  <Sparkles className="w-3 h-3 text-cyan-400" />
                  🤖 Zen AI Chat
                </button>
                <button
                  type="button"
                  onClick={() => applyPresetTemplate("permission")}
                  className="px-2.5 py-1 rounded-lg bg-slate-800/80 hover:bg-slate-700 text-blue-300 border border-blue-500/30 text-[11px] flex items-center gap-1 transition-colors"
                >
                  <Bell className="w-3 h-3 text-blue-400" />
                  🔔 Enable Alerts
                </button>
                <button
                  type="button"
                  onClick={() => applyPresetTemplate("security")}
                  className="px-2.5 py-1 rounded-lg bg-slate-800/80 hover:bg-slate-700 text-emerald-300 border border-emerald-500/30 text-[11px] flex items-center gap-1 transition-colors"
                >
                  <Shield className="w-3 h-3 text-emerald-400" />
                  🛡️ Vault
                </button>
              </div>

              <div>
                <label className="text-xs text-slate-300 block mb-1 font-medium">Notification Title</label>
                <input
                  type="text"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="e.g. ⚡ Claim your +3 Free AI Credits!"
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500 transition-colors"
                />
              </div>

              <div>
                <div className="flex items-center justify-between mb-1">
                  <label className="text-xs text-slate-300 font-medium">Message Body</label>
                  <span className="text-[10px] text-slate-500 font-mono">{body.length} characters</span>
                </div>
                <textarea
                  rows={3}
                  value={body}
                  onChange={(e) => setBody(e.target.value)}
                  placeholder="Type your push message here. Use {{name}} to dynamically insert the user's name..."
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500 resize-none transition-colors"
                />
              </div>

              {/* Action Button & Deep Link Grid */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
                <div>
                  <label className="text-xs text-slate-300 block mb-1 font-medium">Action Button Text</label>
                  <input
                    type="text"
                    value={buttonText}
                    onChange={(e) => setButtonText(e.target.value)}
                    placeholder="e.g. ⚡ Claim Credits or 📄 Set Default"
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500 transition-colors"
                  />
                </div>

                <div>
                  <label className="text-xs text-slate-300 block mb-1 font-medium">Action Deep Link / Target URL</label>
                  <div className="relative">
                    <Link2 className="w-4 h-4 absolute left-3 top-2.5 text-slate-500" />
                    <input
                      type="text"
                      value={targetUrl}
                      onChange={(e) => setTargetUrl(e.target.value)}
                      placeholder="e.g. zenvora://home or zenvora://ai"
                      className="w-full bg-slate-950 border border-slate-800 rounded-xl pl-9 pr-4 py-2.5 text-xs text-cyan-300 placeholder-slate-500 focus:outline-none focus:border-cyan-500 font-mono transition-colors"
                    />
                  </div>
                </div>
              </div>

              {/* Notification Category Urgency */}
              <div>
                <label className="text-xs text-slate-400 block mb-1.5">Notification Category:</label>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
                  {(["reminder", "security", "update", "general"] as const).map((type) => (
                    <button
                      key={type}
                      type="button"
                      onClick={() => setActionType(type)}
                      className={`py-2 px-3 rounded-lg border text-xs capitalize transition-all ${
                        actionType === type
                          ? "bg-slate-800 border-cyan-500 text-white font-semibold shadow-sm"
                          : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700"
                      }`}
                    >
                      {type === "reminder" && "⏰ Reminder"}
                      {type === "security" && "🛡️ Security"}
                      {type === "update" && "🚀 Update"}
                      {type === "general" && "💬 General"}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </div>

          {/* Right Column (5 cols): Live Smartphone Preview & Send Action */}
          <div className="lg:col-span-5 space-y-6">
            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5 shadow-xl space-y-5">
              <div className="flex items-center justify-between">
                <label className="text-xs font-bold text-slate-300 uppercase tracking-wider flex items-center gap-2">
                  <Smartphone className="w-4 h-4 text-cyan-400" />
                  Live Mobile Heads-Up Preview
                </label>
                <span className="text-[11px] px-2 py-0.5 rounded-full bg-emerald-950 text-emerald-400 border border-emerald-800 font-semibold flex items-center gap-1">
                  <span className="w-1.5 h-1.5 rounded-full bg-emerald-400 animate-pulse" />
                  Live Sync
                </span>
              </div>

              {/* Realistic Mobile Device Frame */}
              <div className="mx-auto max-w-[340px] bg-slate-950 border-4 border-slate-800 rounded-[36px] p-3 shadow-2xl relative overflow-hidden">
                {/* Phone Speaker Notch */}
                <div className="w-24 h-4 bg-slate-900 rounded-full mx-auto mb-4 flex items-center justify-center gap-1.5">
                  <div className="w-2.5 h-2.5 rounded-full bg-slate-950 border border-slate-800" />
                  <div className="w-8 h-1 bg-slate-800 rounded-full" />
                </div>

                {/* Status Bar */}
                <div className="flex items-center justify-between text-[11px] text-slate-400 px-2 pb-3 font-semibold">
                  <span>9:41 AM</span>
                  <div className="flex items-center gap-1.5 text-[10px]">
                    <span>5G</span>
                    <span>100%</span>
                  </div>
                </div>

                {/* Simulated Floating Push Notification Card */}
                <div className="bg-slate-900/90 border border-slate-700/80 rounded-2xl p-3.5 shadow-xl space-y-2.5 backdrop-blur-md">
                  <div className="flex items-center justify-between text-[11px] text-slate-400">
                    <div className="flex items-center gap-2">
                      <div className="w-5 h-5 rounded-lg bg-gradient-to-tr from-cyan-600 to-blue-500 flex items-center justify-center text-[10px] text-white font-extrabold shadow-sm">
                        Z
                      </div>
                      <span className="font-bold text-slate-200">Zenvora</span>
                      <span className="text-[10px] text-slate-500">• now</span>
                    </div>
                    <span className="text-[10px] text-cyan-400 capitalize">{actionType}</span>
                  </div>

                  <div>
                    <h4 className="text-xs font-bold text-white tracking-tight leading-snug">
                      {useUserNameTemplate ? title.replace(/\{\{name\}\}/gi, "Ridham") : title}
                    </h4>
                    <p className="text-[11px] text-slate-300 mt-1 line-clamp-3 leading-relaxed">
                      {useUserNameTemplate ? body.replace(/\{\{name\}\}/gi, "Ridham") : body}
                    </p>
                  </div>

                  {buttonText.trim() && (
                    <div className="pt-2 border-t border-slate-800/80 flex items-center justify-between">
                      <div className="px-3 py-1 rounded-lg bg-cyan-600/30 text-cyan-300 border border-cyan-500/50 text-[11px] font-bold flex items-center gap-1 shadow-sm">
                        <span>{buttonText}</span>
                        <ExternalLink className="w-3 h-3 text-cyan-400" />
                      </div>
                      {targetUrl.trim() && (
                        <span className="text-[9px] text-slate-500 font-mono truncate max-w-[110px]">
                          {targetUrl}
                        </span>
                      )}
                    </div>
                  )}
                </div>

                {/* Mock Phone Home Indicator */}
                <div className="w-28 h-1 bg-slate-700/60 rounded-full mx-auto mt-6" />
              </div>

              {/* Audience Reach Summary Card */}
              <div className="p-3.5 rounded-xl bg-slate-950/80 border border-slate-800 text-xs text-slate-400 space-y-1.5">
                <div className="flex items-center justify-between">
                  <span>Selected Audience:</span>
                  <span className="text-white font-semibold capitalize">{targetType.replace(/_/g, " ")}</span>
                </div>
                <div className="flex items-center justify-between">
                  <span>Target Accounts:</span>
                  <span className="text-cyan-400 font-bold">{targetReach.totalCount} users</span>
                </div>
                <div className="flex items-center justify-between">
                  <span>Push-Ready Tokens:</span>
                  <span className="text-emerald-400 font-bold">{targetReach.tokenReadyCount} devices</span>
                </div>
                <div className="flex items-center justify-between">
                  <span>Estimated Speed:</span>
                  <span className="text-slate-300 font-medium">Instant (&lt; 2s via FCM)</span>
                </div>
              </div>

              {/* Big Prominent Dispatch Button */}
              <Button
                variant="primary"
                onClick={handleSend}
                disabled={isSending || targetReach.tokenReadyCount === 0}
                className="w-full flex items-center justify-center gap-2 py-3.5 bg-gradient-to-r from-blue-600 via-cyan-600 to-teal-500 hover:from-blue-500 hover:to-teal-400 font-bold text-white shadow-lg shadow-cyan-900/30 text-sm rounded-xl transition-all"
              >
                {isSending ? (
                  <>
                    <RefreshCw className="w-4 h-4 animate-spin" />
                    <span>Dispatching Broadcast...</span>
                  </>
                ) : (
                  <>
                    <Send className="w-4 h-4" />
                    <span>Send Push Notification Now ({targetReach.tokenReadyCount})</span>
                  </>
                )}
              </Button>
            </div>

            {/* Recent Dispatch History this session */}
            {history.length > 0 && (
              <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-4 shadow-xl space-y-3">
                <div className="text-xs font-bold text-slate-300 uppercase tracking-wider">
                  Recent Dispatches (This Session)
                </div>
                <div className="space-y-2">
                  {history.map((item) => (
                    <div
                      key={item.id}
                      className="p-2.5 rounded-lg bg-slate-950/60 border border-slate-800 flex items-center justify-between text-xs"
                    >
                      <div className="min-w-0 pr-2">
                        <div className="font-semibold text-white truncate">{item.title}</div>
                        <div className="text-[10px] text-slate-400 capitalize">
                          {item.targetType.replace(/_/g, " ")} • {new Date(item.timestamp).toLocaleTimeString()}
                        </div>
                      </div>
                      <span className="px-2 py-0.5 rounded bg-emerald-950 text-emerald-300 border border-emerald-800 text-[10px] font-bold shrink-0">
                        ✓ {item.sentCount} sent
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </DashboardLayout>
  );
}
