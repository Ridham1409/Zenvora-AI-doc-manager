"use client";

import React, { useEffect, useState, useMemo } from "react";
import Link from "next/link";
import { DashboardLayout } from "../components/layout/DashboardLayout";
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from "../components/ui/Card";
import { MetricCard } from "../components/ui/MetricCard";
import { Badge } from "../components/ui/Badge";
import { Button } from "../components/ui/Button";
import { StateView } from "../components/ui/StateView";
import {
  Bell,
  Send,
  Users,
  Clock,
  FileText,
  Sparkles,
  RefreshCw,
  Phone,
  Mail,
  Smartphone,
  Star,
  ExternalLink,
  ChevronRight,
  ShieldCheck,
  CheckCircle,
  AlertTriangle,
  Gift,
  ArrowRight,
  Flame,
  Check,
  Zap,
  ArrowUpRight,
  Crown,
  X,
} from "lucide-react";
import { useAuth } from "../lib/auth/auth-context";
import {
  UserTelemetryItem,
  UsersSummary,
  getCachedUsers,
  loadUserTelemetry,
  subscribeUserTelemetry,
  updateUserRemoteControls,
  OpenRouterStatus,
  fetchOpenRouterStatus,
  resetOpenRouterKeyPool,
} from "../lib/services/user-telemetry-store";
import { Key, ShieldAlert, Cake } from "lucide-react";
import { isBirthdayToday } from "../lib/utils/birthday";
import { UserDetailsModal } from "../components/users/UserDetailsModal";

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

export default function ExecutiveCommandCenter() {
  const { getIdToken } = useAuth();

  // Instant redirect to Google Play referral landing if accessed with ?ref=
  useEffect(() => {
    if (typeof window !== "undefined") {
      const params = new URLSearchParams(window.location.search);
      const ref = params.get("ref") || params.get("code");
      if (ref) {
        window.location.replace("/refer?code=" + encodeURIComponent(ref));
      }
    }
  }, []);

  const [users, setUsers] = useState<UserTelemetryItem[]>(() => getCachedUsers().users);
  const [summary, setSummary] = useState<UsersSummary | null>(() => getCachedUsers().summary);
  const [loading, setLoading] = useState(() => getCachedUsers().users.length === 0);
  const [selectedUser, setSelectedUser] = useState<UserTelemetryItem | null>(null);
  const [openRouterStatus, setOpenRouterStatus] = useState<OpenRouterStatus | null>(null);
  const [isResettingPool, setIsResettingPool] = useState(false);

  const loadOpenRouter = async () => {
    try {
      const status = await fetchOpenRouterStatus();
      setOpenRouterStatus(status);
    } catch (err) {
      console.warn("Could not load openrouter status:", err);
    }
  };

  const handleResetKeyPool = async () => {
    if (!confirm("Are you sure you want to reset the OpenRouter Key Pool back to Key 1 (Primary)?")) return;
    setIsResettingPool(true);
    try {
      const res = await resetOpenRouterKeyPool();
      if (res.success) {
        await loadOpenRouter();
        alert("✅ OpenRouter key pool successfully reset to Key 1 (Primary)!");
      } else {
        alert("❌ Failed to reset key pool: " + res.error);
      }
    } catch (err: any) {
      alert("Error resetting key pool: " + err.message);
    } finally {
      setIsResettingPool(false);
    }
  };

  // Broadcast Notification station state
  const [targetAudience, setTargetAudience] = useState<string>("all");
  const [notifTitle, setNotifTitle] = useState("");
  const [notifBody, setNotifBody] = useState("");
  const [notifButton, setNotifButton] = useState("");
  const [notifUrl, setNotifUrl] = useState("");
  const [notifImage, setNotifImage] = useState("");
  const [isSending, setIsSending] = useState(false);
  const [sendFeedback, setSendFeedback] = useState<string | null>(null);

  // Home Partner Deal Modal state
  const [homePartnerModalItem, setHomePartnerModalItem] = useState<any>(null);
  const [dealTitle, setDealTitle] = useState("");
  const [dealBody, setDealBody] = useState("");
  const [dealButton, setDealButton] = useState("");
  const [dealUrl, setDealUrl] = useState("");
  const [isSendingDeal, setIsSendingDeal] = useState(false);

  const refreshData = async (force = true) => {
    if (users.length === 0) setLoading(true);
    try {
      const [res] = await Promise.all([
        loadUserTelemetry(getIdToken, force),
        loadOpenRouter(),
      ]);
      setUsers(res.users);
      setSummary(res.summary);
    } catch (err: unknown) {
      console.error("Telemetry load failed:", err);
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

  // Funnel calculations
  const totalUsersCount = users.length;
  const step1Completed = useMemo(() => users.filter((u) => u.questNotificationClaimed || u.hasNotificationPermission).length, [users]);
  const step1Stuck = totalUsersCount - step1Completed;

  const step2Completed = useMemo(() => users.filter((u) => u.questDefaultPdfClaimed || u.isDefaultPdfViewer).length, [users]);
  const step2Stuck = totalUsersCount - step2Completed;

  const step3Completed = useMemo(() => users.filter((u) => u.questRateUsClaimed).length, [users]);
  const step3Pending = useMemo(() => users.filter((u) => u.questRateUsStatus === "PENDING_REVIEW").length, [users]);
  const step3Stuck = totalUsersCount - (step3Completed + step3Pending);

  const step4Active = useMemo(() => users.filter((u) => (u.totalReferralsCount || 0) > 0).length, [users]);
  const totalReferralsSum = useMemo(() => users.reduce((acc, u) => acc + (u.totalReferralsCount || 0), 0), [users]);

  // Overall Quest Completion Rate (all 4 steps)
  const fullQuestCompletedCount = useMemo(() => users.filter((u) => (u.questCompletedCount || 0) >= 4).length, [users]);
  const conversionRate = totalUsersCount > 0 ? Math.round((fullQuestCompletedCount / totalUsersCount) * 100) : 0;

  // Preset notification loader
  const applyPreset = (preset: "notif" | "default_pdf" | "rate" | "referral" | "ai_limit") => {
    if (preset === "notif") {
      setTargetAudience("stuck_step1");
      setNotifTitle("🎁 Claim +1 Free AI Query!");
      setNotifBody("Allow notifications in Zenvora now and get instant +1 AI credit added to your account.");
      setNotifButton("Claim +1 Credit");
      setNotifUrl("zenvora://home");
    } else if (preset === "default_pdf") {
      setTargetAudience("stuck_step2");
      setNotifTitle("📄 Read PDFs 5x Faster with AI!");
      setNotifBody("Set Zenvora as your Default PDF Viewer and unlock +2 Free AI Credits immediately.");
      setNotifButton("Make Default (+2)");
      setNotifUrl("zenvora://default_pdf");
    } else if (preset === "rate") {
      setTargetAudience("stuck_step3");
      setNotifTitle("⭐ Unlock +3 Free AI Credits!");
      setNotifBody("Take 10 seconds to rate Zenvora on Google Play Store and unlock +3 AI credits!");
      setNotifButton("Rate & Unlock +3");
      setNotifUrl("https://play.google.com/store/apps/details?id=com.xpeartz.zenvora");
    } else if (preset === "referral") {
      setTargetAudience("all");
      setNotifTitle("👥 Unlimited AI with Friends!");
      setNotifBody("Refer your friends to Zenvora! Get +5 AI Credits automatically whenever a friend joins.");
      setNotifButton("Invite Friends");
      setNotifUrl("zenvora://home");
    } else if (preset === "ai_limit") {
      setTargetAudience("all");
      setNotifTitle("⚡ AI Credits Refill Alert");
      setNotifBody("Your Zen AI query balance is low. Complete quests in the app to earn up to +11 free credits!");
      setNotifButton("Open Zenvora");
      setNotifUrl("zenvora://home");
    } else if (preset === "acko_insurance" as any) {
      setTargetAudience("all");
      setNotifTitle("🚗 Car Insurance Expiring? Save 85% on ACKO!");
      setNotifBody("Hey {{name}}, don't pay high renewal fees. Renew your vehicle insurance online in 2 mins with zero paperwork!");
      setNotifButton("Renew on ACKO");
      setNotifUrl("https://www.acko.com/");
    }
  };

  const handleSendBroadcast = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!notifTitle || !notifBody) return;
    setIsSending(true);
    setSendFeedback(null);
    try {
      const res = await fetch("/api/notifications/send", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          targetType: targetAudience,
          title: notifTitle,
          body: notifBody,
          buttonText: notifButton || undefined,
          targetUrl: notifUrl || undefined,
          imageUrl: notifImage || undefined,
          bannerStyle: notifImage ? "banner" : "standard",
          useUserNameTemplate: true,
        }),
      });
      const data = await res.json();
      if (res.ok && data.success) {
        setSendFeedback(`✅ Dispatched to ${data.sentCount ?? 0} active users!`);
        setTimeout(() => setSendFeedback(null), 5000);
      } else {
        alert("Broadcast failed: " + (data.error || "Unknown error"));
      }
    } catch (err: any) {
      alert("Network error: " + err.message);
    } finally {
      setIsSending(false);
    }
  };

  // Aggregated Upcoming Document Expirations for Home Panel
  const allUpcomingExpiries = useMemo(() => {
    const list: Array<{
      uid: string;
      userName: string;
      userEmail: string;
      userPhone: string;
      documentTitle: string;
      reminderType: string;
      expiryDateFormatted: string;
      expiryTimestamp: number;
      daysRemaining: number;
    }> = [];

    const now = Date.now();
    users.forEach((u) => {
      const reminders = u.activeReminders;
      if (reminders && Array.isArray(reminders)) {
        reminders.forEach((r) => {
          const expTs = Number(r.expiryTimestamp || 0);
          if (expTs > 0) {
            const days = Math.ceil((expTs - now) / (1000 * 60 * 60 * 24));
            list.push({
              uid: u.uid,
              userName: u.name || "Anonymous User",
              userEmail: u.email || "",
              userPhone: u.phoneNumber || "",
              documentTitle: r.documentTitle || "Untitled Document",
              reminderType: r.reminderType || "CUSTOM",
              expiryDateFormatted: r.expiryDateFormatted || new Date(expTs).toLocaleDateString(),
              expiryTimestamp: expTs,
              daysRemaining: days,
            });
          }
        });
      }
    });

    return list.sort((a, b) => a.expiryTimestamp - b.expiryTimestamp);
  }, [users]);

  // 1-Click Home Nudge
  const handleHomeNudge = async (r: any) => {
    try {
      const token = await getIdToken();
      const res = await fetch("/api/notifications/send", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: JSON.stringify({
          title: `⚠️ Document Expiry Alert — ${r.documentTitle}`,
          body: `Hi ${r.userName}, your "${r.documentTitle}" expires on ${r.expiryDateFormatted}. Please renew it to stay compliant!`,
          targetType: "specific",
          targetUserIds: [r.uid],
          buttonText: "View Document",
          targetUrl: "zenvora://home",
        }),
      });
      const data = await res.json();
      if (res.ok && data.success) {
        alert(`✅ Nudge sent to ${r.userName}!`);
      } else {
        alert("Failed to send nudge: " + (data.error || "Unknown error"));
      }
    } catch (err: any) {
      alert("Error: " + err.message);
    }
  };

  const openHomePartnerDeal = (r: any) => {
    setHomePartnerModalItem(r);
    const cat = (r.reminderType + " " + r.documentTitle).toLowerCase();
    if (cat.includes("insurance") || cat.includes("car") || cat.includes("bike")) {
      setDealTitle("🚗 Car Insurance Expiring? Save up to 85% with ACKO!");
      setDealBody(`Hi ${r.userName}, renew your vehicle policy online in 2 mins with zero paperwork on ACKO. Instant digital issuance!`);
      setDealButton("Renew with ACKO");
      setDealUrl("https://www.acko.com/");
    } else if (cat.includes("license") || cat.includes("licence")) {
      setDealTitle("🪪 Driving License Expiry Alert — Parivahan Portal");
      setDealBody(`Hi ${r.userName}, your Driving License validity is ending soon. Complete renewal online via Parivahan Sarathi.`);
      setDealButton("Open Parivahan");
      setDealUrl("https://parivahan.gov.in/");
    } else {
      setDealTitle(`⚠️ Document Expiry Alert — ${r.documentTitle}`);
      setDealBody(`Hi ${r.userName}, your document expires on ${r.expiryDateFormatted}. Renew it today to avoid penalties!`);
      setDealButton("Open Zenvora");
      setDealUrl("zenvora://home");
    }
  };

  const handleSendHomeDeal = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!homePartnerModalItem) return;
    setIsSendingDeal(true);
    try {
      const token = await getIdToken();
      const res = await fetch("/api/notifications/send", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: JSON.stringify({
          title: dealTitle,
          body: dealBody,
          targetType: "specific",
          targetUserIds: [homePartnerModalItem.uid],
          buttonText: dealButton,
          targetUrl: dealUrl,
          bannerStyle: "banner",
        }),
      });
      const data = await res.json();
      if (res.ok && data.success) {
        alert(`🎉 Partner deal sent to ${homePartnerModalItem.userName}!`);
        setHomePartnerModalItem(null);
      } else {
        alert("Failed to send deal: " + (data.error || "Unknown error"));
      }
    } catch (err: any) {
      alert("Error: " + err.message);
    } finally {
      setIsSendingDeal(false);
    }
  };

  // Today's Birthdays
  const todayBirthdays = useMemo(() => {
    return users.filter((u) => !u.isDeleted && isBirthdayToday(u.birthDate));
  }, [users]);

  // Top AI Power Users
  const topAiUsers = useMemo(() => {
    return [...users]
      .sort((a, b) => (b.zenAiQuestionsCount || 0) - (a.zenAiQuestionsCount || 0))
      .slice(0, 5);
  }, [users]);

  // Recent Live Activity Stream
  const recentActivities = useMemo(() => {
    const list: Array<{ userName: string; action: string; details: string; time: number }> = [];
    users.forEach((u) => {
      if (u.recentActivity && Array.isArray(u.recentActivity)) {
        u.recentActivity.forEach((act) => {
          list.push({
            userName: u.name,
            action: act.action,
            details: act.details,
            time: act.timestamp,
          });
        });
      }
    });
    return list.sort((a, b) => b.time - a.time).slice(0, 8);
  }, [users]);

  return (
    <DashboardLayout title="Executive Command Center" subtitle="Quest Funnel & Engagement Engine">
      <div className="space-y-8">
        {/* Top Header Bar */}
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 pb-2 border-b border-slate-800/80">
          <div>
            <div className="flex items-center gap-2">
              <span className="flex h-2.5 w-2.5 rounded-full bg-emerald-500 animate-pulse" />
              <span className="text-xs font-semibold text-emerald-400 tracking-wider uppercase">
                Real-Time Operations Center
              </span>
            </div>
            <h1 className="text-2xl font-extrabold text-white tracking-tight mt-1">
              Zenvora Executive Command Center
            </h1>
            <p className="text-xs text-slate-400 mt-0.5">
              Live funnel conversion tracking, AI query consumption, user telemetry, and 1-click push broadcasts.
            </p>
          </div>

          <div className="flex items-center gap-3">
            <Button
              variant="secondary"
              size="sm"
              onClick={() => refreshData(true)}
              disabled={loading}
              className="flex items-center gap-2"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin text-cyan-400" : ""}`} />
              <span>Refresh Telemetry</span>
            </Button>
            <Link href="/users">
              <Button size="sm" className="bg-gradient-to-r from-cyan-600 to-blue-600 hover:from-cyan-500 hover:to-blue-500 text-white flex items-center gap-2">
                <Users className="w-3.5 h-3.5" />
                <span>Open Users Directory</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </Button>
            </Link>
          </div>
        </div>

        {/* Celebratory Birthday Alert Banner (if any users celebrate today) */}
        {todayBirthdays.length > 0 && (
          <div className="rounded-xl border border-pink-500/40 bg-gradient-to-r from-pink-950/40 via-purple-950/30 to-slate-950 p-4 shadow-lg backdrop-blur flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <div className="p-2.5 rounded-lg bg-pink-500/10 border border-pink-500/30 text-pink-400">
                <Cake className="w-5 h-5 animate-bounce" />
              </div>
              <div>
                <div className="flex items-center gap-2">
                  <span className="text-sm font-bold text-white tracking-wide">
                    🎉 Today&apos;s Birthdays: {todayBirthdays.length} user{todayBirthdays.length > 1 ? "s" : ""} celebrating today!
                  </span>
                  <span className="px-2 py-0.5 rounded-full bg-pink-500 text-slate-950 text-[10px] font-black">
                    Celebrate
                  </span>
                </div>
                <div className="text-xs text-pink-200/80 mt-0.5 flex flex-wrap items-center gap-x-2">
                  <span>Send celebratory gifts and +10 free AI credits:</span>
                  <span className="font-semibold text-white">
                    {todayBirthdays.map((u) => u.name).join(", ")}
                  </span>
                </div>
              </div>
            </div>
            <Link href="/users?filter=birthdays_today" className="shrink-0">
              <Button size="sm" className="bg-pink-600 hover:bg-pink-500 text-white flex items-center gap-1.5 shadow-md shadow-pink-950 text-xs font-bold">
                <Gift className="w-3.5 h-3.5" />
                <span>View &amp; Gift Users</span>
                <ChevronRight className="w-3.5 h-3.5" />
              </Button>
            </Link>
          </div>
        )}

        {/* OpenRouter 4-Key Failover Pool Real-Time Status */}
        <div className="rounded-xl border border-slate-800 bg-gradient-to-r from-slate-900/90 via-slate-900/70 to-slate-950 p-4 shadow-lg backdrop-blur">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div className="flex items-start md:items-center gap-3">
              <div className={`p-2.5 rounded-lg ${
                openRouterStatus?.status === "critical"
                  ? "bg-rose-500/10 border border-rose-500/30 text-rose-400"
                  : openRouterStatus?.status === "warning"
                  ? "bg-amber-500/10 border border-amber-500/30 text-amber-400"
                  : "bg-cyan-500/10 border border-cyan-500/30 text-cyan-400"
              }`}>
                <Key className="w-5 h-5" />
              </div>
              <div>
                <div className="flex items-center gap-2">
                  <span className="text-sm font-bold text-white tracking-wide">
                    OpenRouter AI Key Pool & Auto-Failover
                  </span>
                  <Badge variant={
                    openRouterStatus?.status === "critical"
                      ? "error"
                      : openRouterStatus?.status === "warning"
                      ? "warning"
                      : "connected"
                  }>
                    {openRouterStatus?.status === "critical"
                      ? "⚠️ All Keys Exhausted"
                      : openRouterStatus?.status === "warning"
                      ? `⚠️ Active on Failover Key #${(openRouterStatus?.activeKeyIndex ?? 0) + 1}`
                      : `Active: Key #${(openRouterStatus?.activeKeyIndex ?? 0) + 1} (Operational)`}
                  </Badge>
                </div>
                <div className="text-xs text-slate-400 mt-1 flex flex-wrap items-center gap-x-4 gap-y-1">
                  <span>
                    Current Key: <code className="text-cyan-300 font-mono bg-slate-800/80 px-1.5 py-0.5 rounded">{openRouterStatus?.activeKeyRedacted || "sk-or-v1-998...c344"}</code>
                  </span>
                  <span>Pool: <strong className="text-slate-200">4 API Keys configured</strong></span>
                  <span>Exhausted: <strong className={openRouterStatus?.exhaustedCount ? "text-amber-400 font-bold" : "text-emerald-400"}>{openRouterStatus?.exhaustedCount || 0} / 4</strong></span>
                  {openRouterStatus?.lastFailoverReason && (
                    <span className="text-amber-300/80 italic text-[11px]">
                      Last switch: {openRouterStatus.lastFailoverReason}
                    </span>
                  )}
                </div>
              </div>
            </div>

            <div className="flex items-center gap-2 self-end md:self-auto">
              {(openRouterStatus?.exhaustedCount ?? 0) > 0 && (
                <Button
                  size="sm"
                  variant="outline"
                  onClick={handleResetKeyPool}
                  disabled={isResettingPool}
                  className="text-xs text-amber-300 border-amber-500/40 hover:bg-amber-500/10"
                >
                  <RefreshCw className={`w-3 h-3 mr-1.5 ${isResettingPool ? "animate-spin" : ""}`} />
                  Reset Pool to Key 1
                </Button>
              )}
            </div>
          </div>
        </div>

        {/* 1. KEY SAAS METRICS (KPIs) */}
        <div className="grid grid-cols-2 lg:grid-cols-6 gap-3.5">
          <Card className="bg-gradient-to-br from-slate-900 to-slate-950 border-slate-800 p-4">
            <div className="text-slate-400 text-xs font-medium flex items-center justify-between">
              <span>Total Users</span>
              <Users className="w-4 h-4 text-cyan-400" />
            </div>
            <div className="text-2xl font-extrabold text-white mt-1.5 font-mono">{totalUsersCount}</div>
            <div className="text-[11px] text-emerald-400 font-semibold mt-1">
              +{summary?.activeToday || 0} active today
            </div>
          </Card>

          <Card className="bg-gradient-to-br from-slate-900 to-slate-950 border-slate-800 p-4">
            <div className="text-slate-400 text-xs font-medium flex items-center justify-between">
              <span>Zen AI Queries</span>
              <Sparkles className="w-4 h-4 text-violet-400" />
            </div>
            <div className="text-2xl font-extrabold text-violet-400 mt-1.5 font-mono">
              {summary?.totalZenAiQuestions || 0}
            </div>
            <div className="text-[11px] text-slate-400 mt-1">Queries executed</div>
          </Card>

          <Card className="bg-gradient-to-br from-slate-900 to-slate-950 border-slate-800 p-4">
            <div className="text-slate-400 text-xs font-medium flex items-center justify-between">
              <span>Screen Time</span>
              <Clock className="w-4 h-4 text-emerald-400" />
            </div>
            <div className="text-2xl font-extrabold text-emerald-400 mt-1.5 font-mono">
              {formatDuration(summary?.totalActiveSeconds)}
            </div>
            <div className="text-[11px] text-slate-400 mt-1">Active foreground</div>
          </Card>

          <Card className="bg-gradient-to-br from-slate-900 to-slate-950 border-slate-800 p-4">
            <div className="text-slate-400 text-xs font-medium flex items-center justify-between">
              <span>Storage & Docs</span>
              <FileText className="w-4 h-4 text-blue-400" />
            </div>
            <div className="text-2xl font-extrabold text-white mt-1.5 font-mono">
              {summary?.totalDocuments || 0}
            </div>
            <div className="text-[11px] text-cyan-400 mt-1 font-mono">
              {formatBytes(summary?.totalStorageBytes || 0)} used
            </div>
          </Card>

          <Card className="bg-gradient-to-br from-slate-900 to-slate-950 border-slate-800 p-4">
            <div className="text-slate-400 text-xs font-medium flex items-center justify-between">
              <span>Quest Funnel Done</span>
              <Gift className="w-4 h-4 text-pink-400" />
            </div>
            <div className="text-2xl font-extrabold text-pink-400 mt-1.5 font-mono">{conversionRate}%</div>
            <div className="text-[11px] text-slate-400 mt-1">
              {fullQuestCompletedCount} completed all
            </div>
          </Card>

          <Card className="bg-gradient-to-br from-slate-900 to-purple-950/40 border-purple-900/40 p-4">
            <div className="text-purple-300 text-xs font-medium flex items-center justify-between">
              <span>👑 Pro Subscribers</span>
              <Crown className="w-4 h-4 text-purple-400" />
            </div>
            <div className="text-2xl font-extrabold text-purple-300 mt-1.5 font-mono">
              {summary?.activeSubscribers || 0}
            </div>
            <div className="text-[11px] text-amber-400 font-semibold mt-1">
              {(summary?.expiringSubscribers || 0) > 0 ? `${summary?.expiringSubscribers} expiring soon` : "0 expiring soon"}
            </div>
          </Card>
        </div>

        {/* 1.5 LIVE DOCUMENT EXPIRATIONS & PARTNER MONETIZATION OPPORTUNITIES */}
        <div className="space-y-3">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
            <div>
              <div className="flex items-center gap-2">
                <span className="w-2 h-2 rounded-full bg-amber-400 animate-ping" />
                <h2 className="text-base font-extrabold text-white flex items-center gap-2">
                  <Bell className="w-4 h-4 text-amber-400" />
                  Upcoming User Document Expirations ({allUpcomingExpiries.length})
                </h2>
              </div>
              <p className="text-xs text-slate-400">
                Track expiring insurance, licenses, and official documents. Send instant renewal reminders or offer partner deals (ACKO, Parivahan).
              </p>
            </div>
            <Link href="/reminders" className="text-xs text-cyan-400 hover:text-cyan-300 font-bold flex items-center gap-1">
              <span>Open Expiries Hub</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </Link>
          </div>

          {allUpcomingExpiries.length === 0 ? (
            <div className="p-6 rounded-2xl bg-slate-900/40 border border-slate-800 text-center space-y-1">
              <Bell className="w-6 h-6 text-slate-600 mx-auto" />
              <p className="text-xs text-slate-400 font-semibold">No pending document expiries right now</p>
              <p className="text-[11px] text-slate-500">When users add reminders in Zenvora, they will automatically appear here with 1-click renewal actions.</p>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-3">
              {allUpcomingExpiries.slice(0, 6).map((r) => {
                const isCar = (r.reminderType + " " + r.documentTitle).toLowerCase().includes("insurance") || (r.reminderType + " " + r.documentTitle).toLowerCase().includes("car") || (r.reminderType + " " + r.documentTitle).toLowerCase().includes("bike");
                const daysLabel = r.daysRemaining < 0 ? `Expired ${Math.abs(r.daysRemaining)}d ago` : r.daysRemaining === 0 ? "Expires TODAY" : `${r.daysRemaining}d left`;
                const badgeColor = r.daysRemaining < 0 ? "bg-rose-950 text-rose-300 border-rose-800" : r.daysRemaining <= 7 ? "bg-amber-950 text-amber-300 border-amber-700 font-black animate-pulse" : "bg-slate-900 text-slate-300 border-slate-700";

                return (
                  <div key={r.uid + r.documentTitle} className="p-3.5 rounded-2xl bg-slate-950 border border-slate-800 hover:border-slate-700 transition-all flex flex-col justify-between space-y-3">
                    <div>
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-xs font-bold text-white truncate max-w-[180px]">{r.documentTitle}</span>
                        <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${badgeColor}`}>
                          {daysLabel}
                        </span>
                      </div>
                      <div className="text-[11px] text-slate-400 mt-1 flex items-center justify-between">
                        <span>User: <strong className="text-slate-200">{r.userName}</strong></span>
                        <span className="font-mono text-[10px] text-slate-400">{r.expiryDateFormatted}</span>
                      </div>
                    </div>

                    <div className="flex items-center justify-end gap-2 pt-1 border-t border-slate-900">
                      <button
                        onClick={() => openHomePartnerDeal(r)}
                        className={`px-2.5 py-1 rounded-lg text-[11px] font-bold flex items-center gap-1 transition-colors cursor-pointer ${
                          isCar
                            ? "bg-blue-600 hover:bg-blue-500 text-white shadow"
                            : "bg-slate-800 hover:bg-slate-700 text-amber-300 border border-amber-600/40"
                        }`}
                      >
                        <Gift className="w-3 h-3" />
                        <span>{isCar ? "Offer ACKO" : "Partner Deal"}</span>
                      </button>

                      <button
                        onClick={() => handleHomeNudge(r)}
                        className="px-2.5 py-1 rounded-lg bg-amber-500 hover:bg-amber-400 text-slate-950 text-[11px] font-black flex items-center gap-1 transition-colors cursor-pointer"
                      >
                        <Send className="w-3 h-3" />
                        <span>Nudge</span>
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* 2. FREE AI CREDITS QUEST CONVERSION FUNNEL (CORE USER REQUEST) */}
        <div className="space-y-3">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-base font-bold text-white flex items-center gap-2">
                <Gift className="w-4 h-4 text-pink-400" />
                Free AI Credits Quest Conversion Funnel
              </h2>
              <p className="text-xs text-slate-400">
                Monitor user progress across each step and blast instant push reminders to stuck users.
              </p>
            </div>
            <span className="text-xs text-slate-400 font-mono">
              4 Steps Pipeline • Total {totalUsersCount} Users
            </span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
            {/* Step 1: Notifications */}
            <div className="bg-gradient-to-b from-slate-900 to-slate-950 border border-slate-800 rounded-xl p-4 flex flex-col justify-between space-y-4">
              <div>
                <div className="flex items-center justify-between">
                  <span className="px-2 py-0.5 rounded bg-blue-500/10 text-blue-400 border border-blue-500/20 text-[11px] font-bold">
                    STEP 1
                  </span>
                  <span className="text-xs font-bold text-blue-400 font-mono">+1 Credit</span>
                </div>
                <h3 className="text-sm font-bold text-white mt-2 flex items-center gap-1.5">
                  <Bell className="w-4 h-4 text-blue-400" />
                  Allow Notifications
                </h3>
                <p className="text-[11px] text-slate-400 mt-1">
                  Enables push alerts, document ready notices, and referral bonuses.
                </p>

                <div className="mt-3 space-y-1.5">
                  <div className="flex justify-between text-xs">
                    <span className="text-emerald-400 font-semibold">{step1Completed} Allowed</span>
                    <span className="text-red-400 font-semibold">{step1Stuck} Stuck ❌</span>
                  </div>
                  <div className="w-full bg-slate-800 h-2 rounded-full overflow-hidden">
                    <div
                      className="bg-blue-500 h-full rounded-full transition-all duration-500"
                      style={{ width: `${totalUsersCount > 0 ? (step1Completed / totalUsersCount) * 100 : 0}%` }}
                    />
                  </div>
                </div>
              </div>

              <Button
                size="sm"
                variant="secondary"
                onClick={() => applyPreset("notif")}
                className="w-full text-xs font-semibold flex items-center justify-center gap-1.5 hover:border-blue-500/50 hover:text-blue-300"
              >
                <Zap className="w-3.5 h-3.5 text-blue-400" />
                Blast Step 1 Reminder ({step1Stuck})
              </Button>
            </div>

            {/* Step 2: Default PDF Reader */}
            <div className="bg-gradient-to-b from-slate-900 to-slate-950 border border-slate-800 rounded-xl p-4 flex flex-col justify-between space-y-4">
              <div>
                <div className="flex items-center justify-between">
                  <span className="px-2 py-0.5 rounded bg-amber-500/10 text-amber-400 border border-amber-500/20 text-[11px] font-bold">
                    STEP 2
                  </span>
                  <span className="text-xs font-bold text-amber-400 font-mono">+2 Credits</span>
                </div>
                <h3 className="text-sm font-bold text-white mt-2 flex items-center gap-1.5">
                  <FileText className="w-4 h-4 text-amber-400" />
                  Default PDF Reader
                </h3>
                <p className="text-[11px] text-slate-400 mt-1">
                  Opens PDFs directly from WhatsApp & Chrome with 5ms instant AI chat.
                </p>

                <div className="mt-3 space-y-1.5">
                  <div className="flex justify-between text-xs">
                    <span className="text-emerald-400 font-semibold">{step2Completed} Set Default</span>
                    <span className="text-red-400 font-semibold">{step2Stuck} Stuck ❌</span>
                  </div>
                  <div className="w-full bg-slate-800 h-2 rounded-full overflow-hidden">
                    <div
                      className="bg-amber-500 h-full rounded-full transition-all duration-500"
                      style={{ width: `${totalUsersCount > 0 ? (step2Completed / totalUsersCount) * 100 : 0}%` }}
                    />
                  </div>
                </div>
              </div>

              <Button
                size="sm"
                variant="secondary"
                onClick={() => applyPreset("default_pdf")}
                className="w-full text-xs font-semibold flex items-center justify-center gap-1.5 hover:border-amber-500/50 hover:text-amber-300"
              >
                <Zap className="w-3.5 h-3.5 text-amber-400" />
                Blast Step 2 Reminder ({step2Stuck})
              </Button>
            </div>

            {/* Step 3: Rate Us on Play Store */}
            <div className="bg-gradient-to-b from-slate-900 to-slate-950 border border-slate-800 rounded-xl p-4 flex flex-col justify-between space-y-4">
              <div>
                <div className="flex items-center justify-between">
                  <span className="px-2 py-0.5 rounded bg-pink-500/10 text-pink-400 border border-pink-500/20 text-[11px] font-bold">
                    STEP 3
                  </span>
                  <span className="text-xs font-bold text-pink-400 font-mono">+3 Credits</span>
                </div>
                <h3 className="text-sm font-bold text-white mt-2 flex items-center gap-1.5">
                  <Star className="w-4 h-4 text-pink-400" />
                  Rate on Play Store
                </h3>
                <p className="text-[11px] text-slate-400 mt-1">
                  Reviews verified automatically after 3 minutes cooldown.
                </p>

                <div className="mt-3 space-y-1.5">
                  <div className="flex justify-between text-xs">
                    <span className="text-emerald-400 font-semibold">{step3Completed} Claimed</span>
                    {step3Pending > 0 ? (
                      <span className="text-amber-300 font-semibold animate-pulse">
                        {step3Pending} In Review ⏳
                      </span>
                    ) : (
                      <span className="text-red-400 font-semibold">{step3Stuck} Not Rated</span>
                    )}
                  </div>
                  <div className="w-full bg-slate-800 h-2 rounded-full overflow-hidden">
                    <div
                      className="bg-pink-500 h-full rounded-full transition-all duration-500"
                      style={{ width: `${totalUsersCount > 0 ? (step3Completed / totalUsersCount) * 100 : 0}%` }}
                    />
                  </div>
                </div>
              </div>

              <div className="space-y-1.5">
                {step3Pending > 0 && (
                  <Link href="/users?filter=rate_pending" className="block">
                    <button className="w-full py-1 text-[11px] font-semibold rounded bg-amber-500/20 text-amber-300 border border-amber-500/40 hover:bg-amber-500/30 transition-colors">
                      ⭐ View {step3Pending} Pending Reviews
                    </button>
                  </Link>
                )}
                <Button
                  size="sm"
                  variant="secondary"
                  onClick={() => applyPreset("rate")}
                  className="w-full text-xs font-semibold flex items-center justify-center gap-1.5 hover:border-pink-500/50 hover:text-pink-300"
                >
                  <Zap className="w-3.5 h-3.5 text-pink-400" />
                  Blast Step 3 Reminder ({step3Stuck})
                </Button>
              </div>
            </div>

            {/* Step 4: Refer Friends */}
            <div className="bg-gradient-to-b from-slate-900 to-slate-950 border border-slate-800 rounded-xl p-4 flex flex-col justify-between space-y-4">
              <div>
                <div className="flex items-center justify-between">
                  <span className="px-2 py-0.5 rounded bg-emerald-500/10 text-emerald-400 border border-emerald-500/20 text-[11px] font-bold">
                    STEP 4
                  </span>
                  <span className="text-xs font-bold text-emerald-400 font-mono">+5/Friend</span>
                </div>
                <h3 className="text-sm font-bold text-white mt-2 flex items-center gap-1.5">
                  <Sparkles className="w-4 h-4 text-emerald-400" />
                  Referral Viral Loop
                </h3>
                <p className="text-[11px] text-slate-400 mt-1">
                  Each invited friend who uploads first document grants +5 credits.
                </p>

                <div className="mt-3 space-y-1.5">
                  <div className="flex justify-between text-xs">
                    <span className="text-emerald-400 font-semibold">{step4Active} Referrers</span>
                    <span className="text-cyan-400 font-semibold">{totalReferralsSum} Total Joins</span>
                  </div>
                  <div className="w-full bg-slate-800 h-2 rounded-full overflow-hidden">
                    <div
                      className="bg-emerald-500 h-full rounded-full transition-all duration-500"
                      style={{ width: `${totalUsersCount > 0 ? (step4Active / totalUsersCount) * 100 : 0}%` }}
                    />
                  </div>
                </div>
              </div>

              <Button
                size="sm"
                variant="secondary"
                onClick={() => applyPreset("referral")}
                className="w-full text-xs font-semibold flex items-center justify-center gap-1.5 hover:border-emerald-500/50 hover:text-emerald-300"
              >
                <Zap className="w-3.5 h-3.5 text-emerald-400" />
                Blast Referral Campaign
              </Button>
            </div>
          </div>
        </div>

        {/* 3. BROADCAST NOTIFICATION STATION (WITH LIVE MOBILE PREVIEW) */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <Card className="lg:col-span-2 bg-slate-950 border-slate-800 p-6 space-y-5">
            <div className="flex items-center justify-between flex-wrap gap-2">
              <div>
                <h3 className="text-base font-bold text-white flex items-center gap-2">
                  <Send className="w-4 h-4 text-cyan-400" />
                  Interactive Push Notification Broadcast Station
                </h3>
                <p className="text-xs text-slate-400 mt-0.5">
                  Send system-level alerts to all users or target by quest drop-off stage.
                </p>
              </div>
              {sendFeedback && (
                <span className="px-3 py-1 rounded bg-emerald-950 text-emerald-300 border border-emerald-800 text-xs font-semibold">
                  {sendFeedback}
                </span>
              )}
            </div>

            {/* Quick Templates */}
            <div>
              <label className="text-xs text-slate-400 font-medium">Quick 1-Click Templates:</label>
              <div className="flex flex-wrap gap-2 mt-1.5">
                <button
                  type="button"
                  onClick={() => applyPreset("notif")}
                  className="px-2.5 py-1 rounded-lg bg-blue-950/50 text-blue-300 border border-blue-800/60 hover:bg-blue-900/40 text-xs font-medium"
                >
                  🔔 Step 1 (+1 Credit)
                </button>
                <button
                  type="button"
                  onClick={() => applyPreset("default_pdf")}
                  className="px-2.5 py-1 rounded-lg bg-amber-950/50 text-amber-300 border border-amber-800/60 hover:bg-amber-900/40 text-xs font-medium"
                >
                  📄 Step 2 (+2 Credits)
                </button>
                <button
                  type="button"
                  onClick={() => applyPreset("rate")}
                  className="px-2.5 py-1 rounded-lg bg-pink-950/50 text-pink-300 border border-pink-800/60 hover:bg-pink-900/40 text-xs font-medium"
                >
                  ⭐ Step 3 (+3 Credits)
                </button>
                <button
                  type="button"
                  onClick={() => applyPreset("referral")}
                  className="px-2.5 py-1 rounded-lg bg-emerald-950/50 text-emerald-300 border border-emerald-800/60 hover:bg-emerald-900/40 text-xs font-medium"
                >
                  👥 Step 4 (+5 Credits)
                </button>
                <button
                  type="button"
                  onClick={() => applyPreset("ai_limit")}
                  className="px-2.5 py-1 rounded-lg bg-violet-950/50 text-violet-300 border border-violet-800/60 hover:bg-violet-900/40 text-xs font-medium"
                >
                  ⚡ AI Refill Alert
                </button>
              </div>
            </div>

            <form onSubmit={handleSendBroadcast} className="space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                <div>
                  <label className="text-xs text-slate-400 font-medium">Target Audience Group</label>
                  <select
                    value={targetAudience}
                    onChange={(e) => setTargetAudience(e.target.value)}
                    className="w-full mt-1 px-3 py-2 rounded-lg bg-slate-900 border border-slate-700 text-white text-xs focus:outline-none focus:border-cyan-500"
                  >
                    <option value="all">📢 All Users ({totalUsersCount})</option>
                    <option value="stuck_step1">🔔 Stuck on Step 1: Notifications ({step1Stuck})</option>
                    <option value="stuck_step2">📄 Stuck on Step 2: Default PDF ({step2Stuck})</option>
                    <option value="stuck_step3">⭐ Stuck on Step 3: Rate Us ({step3Stuck})</option>
                    <option value="rate_us_pending">⏳ Rate Us: Pending Verification ({step3Pending})</option>
                    <option value="inactive">💤 Inactive Users (&gt; 7 Days)</option>
                  </select>
                </div>

                <div>
                  <label className="text-xs text-slate-400 font-medium">Action Button Text (Optional)</label>
                  <input
                    type="text"
                    placeholder="e.g. Claim +2 Credits"
                    value={notifButton}
                    onChange={(e) => setNotifButton(e.target.value)}
                    className="w-full mt-1 px-3 py-2 rounded-lg bg-slate-900 border border-slate-700 text-white text-xs placeholder-slate-600 focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <div>
                  <label className="text-xs text-slate-400 font-medium">Banner Image URL (Optional)</label>
                  <input
                    type="url"
                    placeholder="https://.../banner.png"
                    value={notifImage}
                    onChange={(e) => setNotifImage(e.target.value)}
                    className="w-full mt-1 px-3 py-2 rounded-lg bg-slate-900 border border-slate-700 text-white text-xs placeholder-slate-600 focus:outline-none focus:border-cyan-500 font-mono text-[11px]"
                  />
                </div>
              </div>

              <div>
                <label className="text-xs text-slate-400 font-medium">Notification Title</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Read Documents Instantly with AI"
                  value={notifTitle}
                  onChange={(e) => setNotifTitle(e.target.value)}
                  className="w-full mt-1 px-3 py-2 rounded-lg bg-slate-900 border border-slate-700 text-white text-xs placeholder-slate-600 focus:outline-none focus:border-cyan-500"
                />
              </div>

              <div>
                <label className="text-xs text-slate-400 font-medium">Message Body</label>
                <textarea
                  rows={3}
                  required
                  placeholder="e.g. Hey {{name}}, make Zenvora your default PDF viewer and claim +2 Free AI credits!"
                  value={notifBody}
                  onChange={(e) => setNotifBody(e.target.value)}
                  className="w-full mt-1 px-3 py-2 rounded-lg bg-slate-900 border border-slate-700 text-white text-xs placeholder-slate-600 focus:outline-none focus:border-cyan-500 resize-none"
                />
              </div>

              <div className="flex items-center justify-between gap-4 pt-2">
                <span className="text-[11px] text-slate-500">
                  ⚡ Supports {'{{name}}'} auto-replacement & wakes up locked devices.
                </span>
                <Button
                  type="submit"
                  disabled={isSending || !notifTitle || !notifBody}
                  className="bg-gradient-to-r from-cyan-600 to-blue-600 hover:from-cyan-500 hover:to-blue-500 text-white font-semibold text-xs flex items-center gap-2"
                >
                  <Send className="w-3.5 h-3.5" />
                  <span>{isSending ? "Broadcasting..." : "Dispatch Broadcast"}</span>
                </Button>
              </div>
            </form>
          </Card>

          {/* Live Mobile Push Preview */}
          <Card className="bg-slate-950 border-slate-800 p-5 flex flex-col justify-between">
            <div>
              <div className="flex items-center justify-between pb-3 border-b border-slate-800">
                <span className="text-xs font-bold text-slate-400 uppercase tracking-wider flex items-center gap-1.5">
                  <Smartphone className="w-4 h-4 text-cyan-400" />
                  Device Heads-up Preview
                </span>
                <span className="text-[10px] text-slate-500">Samsung S23 / Android 14</span>
              </div>

              {/* Notification Banner Replica */}
              <div className="mt-6 p-3.5 rounded-2xl bg-slate-900/90 border border-slate-700 shadow-2xl space-y-2">
                <div className="flex items-center justify-between text-[11px] text-slate-400">
                  <div className="flex items-center gap-1.5">
                    <div className="w-4 h-4 rounded bg-cyan-600 flex items-center justify-center text-[10px] text-white font-bold">
                      Z
                    </div>
                    <span className="font-semibold text-white">Zenvora</span>
                    <span>• now</span>
                  </div>
                  <ChevronRight className="w-3 h-3 text-slate-500" />
                </div>

                <div>
                  <h4 className="text-xs font-bold text-white">
                    {notifTitle || "Notification Title"}
                  </h4>
                  <p className="text-[11px] text-slate-300 mt-0.5 leading-relaxed">
                    {notifBody || "This is how your notification looks on user devices even when phone is locked or app is closed."}
                  </p>
                </div>

                {notifImage && (
                  <div className="rounded-xl overflow-hidden border border-slate-700/60 max-h-36">
                    <img
                      src={notifImage}
                      alt="Push Banner"
                      className="w-full h-auto object-cover"
                      onError={(e) => {
                        (e.target as HTMLElement).style.display = 'none';
                      }}
                    />
                  </div>
                )}

                {notifButton && (
                  <div className="pt-1 flex justify-end">
                    <span className="px-3 py-1 rounded bg-cyan-600 text-white text-[10px] font-bold shadow">
                      {notifButton}
                    </span>
                  </div>
                )}
              </div>
            </div>

            <div className="mt-6 p-3 rounded-xl bg-slate-900/40 border border-slate-800/80 text-[11px] text-slate-400 space-y-1">
              <div className="font-semibold text-slate-300 flex items-center gap-1">
                <ShieldCheck className="w-3.5 h-3.5 text-emerald-400" />
                Zero-Leak Privacy Protocol
              </div>
              <p className="text-[10px] text-slate-500">
                Only FCM push tokens are used. Zero document content or photos are ever involved in notifications.
              </p>
            </div>
          </Card>
        </div>

        {/* 4. REAL-TIME ACTIVITY STREAM & TOP AI USERS */}
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          {/* Recent Live Activity Stream */}
          <Card className="bg-slate-950 border-slate-800 p-5 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-white flex items-center gap-2">
                <Flame className="w-4 h-4 text-amber-400" />
                Live User Activity Stream
              </h3>
              <span className="text-[11px] text-slate-500">Latest telemetry logs</span>
            </div>

            {recentActivities.length === 0 ? (
              <div className="py-8 text-center text-xs text-slate-500">
                No recent activity events recorded yet.
              </div>
            ) : (
              <div className="space-y-2.5">
                {recentActivities.map((act, i) => (
                  <div
                    key={i}
                    className="p-2.5 rounded-lg bg-slate-900/50 border border-slate-800/70 flex items-center justify-between text-xs"
                  >
                    <div className="space-y-0.5">
                      <div className="font-semibold text-white flex items-center gap-1.5">
                        <span className="text-cyan-400">{act.userName}:</span>
                        <span>{act.action}</span>
                      </div>
                      <div className="text-[11px] text-slate-400 truncate max-w-xs">{act.details}</div>
                    </div>
                    <span className="text-[10px] text-slate-500 font-mono shrink-0">
                      {formatTimeAgo(act.time)}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </Card>

          {/* Top AI Power Users Spotlight */}
          <Card className="bg-slate-950 border-slate-800 p-5 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-white flex items-center gap-2">
                <Sparkles className="w-4 h-4 text-violet-400" />
                Top Zen AI Power Users
              </h3>
              <Link href="/users" className="text-[11px] text-cyan-400 hover:underline flex items-center gap-1">
                <span>View All</span>
                <ArrowRight className="w-3 h-3" />
              </Link>
            </div>

            <div className="space-y-2.5">
              {topAiUsers.map((u) => (
                <div
                  key={u.uid}
                  className="p-3 rounded-lg bg-slate-900/50 border border-slate-800/70 flex items-center justify-between gap-3 text-xs"
                >
                  <div className="flex items-center gap-3">
                    <div className="w-9 h-9 rounded-xl bg-violet-600 text-white font-bold flex items-center justify-center text-sm shadow shrink-0">
                      {(u.name.charAt(0) || "U").toUpperCase()}
                    </div>
                    <div>
                      <div className="font-bold text-white flex items-center gap-1.5">
                        <span>{u.name}</span>
                        {u.adsDisabled && (
                          <span className="px-1.5 py-0.2 rounded bg-amber-500/20 text-amber-300 text-[9px] font-bold">
                            VIP
                          </span>
                        )}
                      </div>
                      <div className="text-[11px] text-slate-400 font-mono">{u.email || u.phoneNumber || "No contact"}</div>
                    </div>
                  </div>

                  <div className="flex items-center gap-3">
                    <div className="text-right">
                      <div className="font-bold text-violet-400 font-mono text-sm">
                        {u.zenAiQuestionsCount || 0} Queries
                      </div>
                      <div className="text-[10px] text-slate-500">{u.aiCreditsRemaining ?? 1} credits left</div>
                    </div>

                    <button
                      onClick={() => setSelectedUser(u)}
                      className="p-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 transition-colors"
                      title="Manage User"
                    >
                      <ExternalLink className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </Card>
        </div>
      </div>

      {/* User Details Modal */}
      <UserDetailsModal
        user={selectedUser}
        isOpen={Boolean(selectedUser)}
        onClose={() => setSelectedUser(null)}
        onUserUpdated={() => refreshData(true)}
      />

      {/* Home Expiry Partner Offer Composer Modal */}
      {homePartnerModalItem && (
        <div className="fixed inset-0 z-50 bg-black/80 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="w-full max-w-lg bg-slate-900 border border-slate-800 rounded-3xl p-6 shadow-2xl space-y-4 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-3 border-b border-slate-800">
              <div className="flex items-center gap-2">
                <div className="w-8 h-8 rounded-xl bg-gradient-to-tr from-blue-600 to-cyan-500 flex items-center justify-center text-white">
                  <Gift className="w-4 h-4" />
                </div>
                <div>
                  <h2 className="text-sm font-black text-white">Send Partner Renewal Offer</h2>
                  <p className="text-[11px] text-slate-400">
                    Target: <strong className="text-slate-200">{homePartnerModalItem.userName}</strong> ({homePartnerModalItem.documentTitle})
                  </p>
                </div>
              </div>
              <button onClick={() => setHomePartnerModalItem(null)} className="text-slate-400 hover:text-white p-1">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSendHomeDeal} className="space-y-3">
              <div>
                <label className="text-xs font-semibold text-slate-300 block mb-1">Notification Title:</label>
                <input
                  type="text"
                  value={dealTitle}
                  onChange={(e) => setDealTitle(e.target.value)}
                  required
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-cyan-500"
                />
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-300 block mb-1">Message Body:</label>
                <textarea
                  rows={3}
                  value={dealBody}
                  onChange={(e) => setDealBody(e.target.value)}
                  required
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl p-3 text-xs text-white focus:outline-none focus:border-cyan-500"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-300 block mb-1">CTA Button Text:</label>
                  <input
                    type="text"
                    value={dealButton}
                    onChange={(e) => setDealButton(e.target.value)}
                    required
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-cyan-500"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-300 block mb-1">Target Deep-Link / URL:</label>
                  <input
                    type="text"
                    value={dealUrl}
                    onChange={(e) => setDealUrl(e.target.value)}
                    required
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-cyan-500 font-mono text-[11px]"
                  />
                </div>
              </div>

              <div className="p-3 rounded-xl bg-slate-950 border border-slate-800 space-y-1">
                <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider block">
                  Preview:
                </span>
                <div className="text-xs font-bold text-white">{dealTitle}</div>
                <div className="text-[11px] text-slate-300">{dealBody}</div>
                <div className="pt-1">
                  <span className="inline-block px-2.5 py-1 rounded-lg bg-blue-600 text-white text-[10px] font-bold">
                    {dealButton}
                  </span>
                </div>
              </div>

              <div className="flex items-center justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setHomePartnerModalItem(null)}
                  className="px-4 py-2 rounded-xl text-slate-400 hover:text-white text-xs font-semibold cursor-pointer"
                >
                  Cancel
                </button>
                <Button
                  type="submit"
                  disabled={isSendingDeal}
                  className="bg-gradient-to-r from-blue-600 to-cyan-600 hover:from-blue-500 hover:to-cyan-500 text-white font-semibold text-xs flex items-center gap-1.5"
                >
                  <Send className={`w-3.5 h-3.5 ${isSendingDeal ? "animate-spin" : ""}`} />
                  <span>{isSendingDeal ? "Sending Offer..." : "Send Partner Offer"}</span>
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}
    </DashboardLayout>
  );
}
