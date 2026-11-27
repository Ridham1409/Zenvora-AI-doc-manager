"use client";

import React, { useState, useEffect, useMemo } from "react";
import Link from "next/link";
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
  History,
  BookmarkPlus,
  Bookmark,
  Trash2,
  ArrowRight,
  Copy,
  Filter,
  Layers,
  BarChart3,
  Rocket,
  MessageSquare,
  Tag,
  Volume2,
} from "lucide-react";
import { Button } from "../../components/ui/Button";
import {
  UserTelemetryItem,
  getCachedUsers,
  loadUserTelemetry,
  subscribeUserTelemetry,
  getSubscriptionTimeRemaining,
} from "../../lib/services/user-telemetry-store";
import { useAuth } from "../../lib/auth/auth-context";

interface BroadcastRecord {
  id: string;
  title: string;
  body: string;
  buttonText?: string;
  targetUrl?: string;
  targetType: string;
  actionType: string;
  sentCount: number;
  failedCount?: number;
  totalRecipients?: number;
  createdMillis: number;
}

interface NotificationTemplate {
  id: string;
  name: string;
  title: string;
  body: string;
  buttonText?: string;
  targetUrl?: string;
  targetType: string;
  actionType: "general" | "reminder" | "security" | "update";
  tag: string;
  createdMillis: number;
}

const CURATED_DEFAULT_TEMPLATES: NotificationTemplate[] = [
  {
    id: "curated-v9-upgrade",
    name: "🚀 Version 9 Upgrade Nudge",
    title: "⚡ Zenvora v9 is Live: Supercharged & Deep-Link Ready!",
    body: "Hey {{name}}, update to Version 9 today on Google Play for instant file opening, boosted Zen AI & zero lag!",
    buttonText: "🚀 Update to v9",
    targetUrl: "https://play.google.com/apps/testing/com.xpeartz.zenvora",
    targetType: "v8_users",
    actionType: "update",
    tag: "Upgrades",
    createdMillis: Date.now() - 3600000,
  },
  {
    id: "curated-default-pdf",
    name: "📄 Default PDF Quest (+2 Credits)",
    title: "⚡ Set Zenvora as Default PDF Viewer",
    body: "Hey {{name}}, make Zenvora your default PDF reader to open docs instantly and claim +2 Free AI Credits!",
    buttonText: "📄 Set as Default",
    targetUrl: "zenvora://settings/default_pdf",
    targetType: "not_default_pdf",
    actionType: "update",
    tag: "Quests",
    createdMillis: Date.now() - 7200000,
  },
  {
    id: "curated-rate-us",
    name: "⭐ Rate Us Quest (+3 Credits)",
    title: "⭐ Your opinion matters to us!",
    body: "Hey {{name}}, rate Zenvora on Google Play to help us grow and unlock +3 Free AI Credits instantly!",
    buttonText: "⭐ Rate on Play Store",
    targetUrl: "zenvora://rate_us",
    targetType: "all",
    actionType: "reminder",
    tag: "Quests",
    createdMillis: Date.now() - 10800000,
  },
  {
    id: "curated-pro-renewal",
    name: "👑 Pro Renewal & Expiry Alert",
    title: "👑 Keep Your Zenvora Pro Benefits Active",
    body: "Hey {{name}}, your Zenvora Pro subscription is expiring soon. Renew today to keep unlimited Zen AI & zero ads!",
    buttonText: "👑 Renew Pro Plan",
    targetUrl: "zenvora://subscription",
    targetType: "expiring_pro",
    actionType: "reminder",
    tag: "Retention",
    createdMillis: Date.now() - 14400000,
  },
  {
    id: "curated-ai-chat",
    name: "🤖 Zen AI Feature Discovery",
    title: "🤖 Read & Chat with Your PDFs using Zen AI",
    body: "Hey {{name}}, ask questions, summarize multi-page invoices, and extract tables with one tap using Zen AI!",
    buttonText: "⚡ Try Zen AI Now",
    targetUrl: "zenvora://ai",
    targetType: "all",
    actionType: "update",
    tag: "Feature",
    createdMillis: Date.now() - 18000000,
  },
];

interface ScheduledRecord {
  id: string;
  title: string;
  body: string;
  targetType: string;
  targetUserIds?: string[];
  buttonText?: string;
  targetUrl?: string;
  scheduledFor: number;
  scheduledDateStr: string;
  actionType: string;
  status: "pending" | "sent" | "cancelled" | "failed";
  createdAt: number;
  sentAt?: number;
  sentCount?: number;
  totalRecipients?: number;
  error?: string;
}

export default function NotificationsPage() {
  const { getIdToken } = useAuth();
  const [activeTab, setActiveTab] = useState<"compose" | "scheduled" | "history" | "templates" | "analytics">("compose");

  // Form State
  const [targetType, setTargetType] = useState<
    "all" | "guests" | "v8_users" | "inactive" | "not_default_pdf" | "no_permission" | "rate_us_pending" | "expiring_pro" | "specific"
  >("all");

  const [title, setTitle] = useState("Your documents are safe with Zenvora 🛡️");
  const [body, setBody] = useState("Hey {{name}}, don't forget to organize your latest receipts and documents today!");
  const [buttonText, setButtonText] = useState("⚡ Open Zenvora");
  const [targetUrl, setTargetUrl] = useState("zenvora://home");
  const [imageUrl, setImageUrl] = useState("");
  const [bannerStyle, setBannerStyle] = useState<"standard" | "banner" | "image">("banner");
  const [actionType, setActionType] = useState<"general" | "reminder" | "security" | "update">("reminder");
  const [useUserNameTemplate, setUseUserNameTemplate] = useState(true);

  // Scheduling State
  const [isScheduled, setIsScheduled] = useState(false);
  const [scheduledDateTime, setScheduledDateTime] = useState("");
  const [scheduledList, setScheduledList] = useState<ScheduledRecord[]>([]);
  const [isLoadingScheduled, setIsLoadingScheduled] = useState(false);
  const [expiryAlerts, setExpiryAlerts] = useState<
    Array<{
      reminderId: string;
      userUid: string;
      userName: string;
      userEmail: string;
      documentTitle: string;
      reminderType: string;
      expiryTimestamp: number;
      expiryDateFormatted: string;
      daysBefore: number;
      scheduledAt: number;
      scheduledDateStr: string;
      title: string;
      body: string;
      status: "scheduled" | "sent" | "skipped_past";
    }>
  >([]);

  // User Directory State
  const [users, setUsers] = useState<UserTelemetryItem[]>([]);
  const [selectedUserIds, setSelectedUserIds] = useState<string[]>([]);
  const [searchUserQuery, setSearchUserQuery] = useState("");
  const [userListFilter, setUserListFilter] = useState<"all" | "v8" | "not_default_pdf" | "no_permission" | "rate_pending" | "pro">("all");
  const [isLoadingUsers, setIsLoadingUsers] = useState(false);

  // History & Templates State
  const [broadcastHistory, setBroadcastHistory] = useState<BroadcastRecord[]>([]);
  const [isLoadingHistory, setIsLoadingHistory] = useState(false);
  const [historySearchQuery, setHistorySearchQuery] = useState("");
  const [historyFilterTag, setHistoryFilterTag] = useState<string>("all");

  const [templates, setTemplates] = useState<NotificationTemplate[]>(CURATED_DEFAULT_TEMPLATES);
  const [isLoadingTemplates, setIsLoadingTemplates] = useState(false);
  const [templateSearchQuery, setTemplateSearchQuery] = useState("");
  const [templateFilterTag, setTemplateFilterTag] = useState<string>("All");

  // Save Template Modal State
  const [showSaveTemplateModal, setShowSaveTemplateModal] = useState(false);
  const [newTemplateName, setNewTemplateName] = useState("");
  const [newTemplateTag, setNewTemplateTag] = useState("Custom");
  const [isSavingTemplate, setIsSavingTemplate] = useState(false);

  // Dispatch Execution State
  const [isSending, setIsSending] = useState(false);
  const [resultMessage, setResultMessage] = useState<{ type: "success" | "error"; text: string; details?: string } | null>(null);
  const [showConfigHelp, setShowConfigHelp] = useState(false);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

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
      } else if (
        target &&
        ["all", "v8_users", "inactive", "not_default_pdf", "no_permission", "rate_us_pending", "expiring_pro", "specific"].includes(target)
      ) {
        setTargetType(target as any);
      }
    }

    loadHistory();
    loadTemplates();
    loadScheduledList();

    // Periodic check to trigger due scheduled notifications & sync queue
    const interval = setInterval(() => {
      triggerDueDispatches();
      loadScheduledList();
    }, 60000);

    return () => {
      unsubscribe();
      clearInterval(interval);
    };
  }, []);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3500);
  };

  // Fetch past broadcast history from server
  const loadHistory = async () => {
    setIsLoadingHistory(true);
    try {
      const token = await getIdToken();
      const res = await fetch("/api/notifications/history", {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      const data = await res.json();
      if (data.success && Array.isArray(data.broadcasts)) {
        // Merge with local storage fallback if any
        let localSaved: BroadcastRecord[] = [];
        try {
          localSaved = JSON.parse(localStorage.getItem("zenvora_broadcast_history") || "[]");
        } catch {}

        const combined = [...data.broadcasts];
        for (const item of localSaved) {
          if (!combined.some((b) => b.id === item.id)) {
            combined.push(item);
          }
        }
        combined.sort((a, b) => b.createdMillis - a.createdMillis);
        setBroadcastHistory(combined);
      }
    } catch (err) {
      console.warn("Failed to load history from API:", err);
      try {
        const localSaved = JSON.parse(localStorage.getItem("zenvora_broadcast_history") || "[]");
        setBroadcastHistory(localSaved);
      } catch {}
    } finally {
      setIsLoadingHistory(false);
    }
  };

  // Fetch custom templates from server
  const loadTemplates = async () => {
    setIsLoadingTemplates(true);
    try {
      const token = await getIdToken();
      const res = await fetch("/api/notifications/templates", {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      const data = await res.json();
      if (data.success && Array.isArray(data.templates)) {
        // Combine server templates with default curated templates
        const combined = [...CURATED_DEFAULT_TEMPLATES];
        for (const t of data.templates) {
          if (!combined.some((c) => c.id === t.id)) {
            combined.unshift(t);
          }
        }
        setTemplates(combined);
      }
    } catch (err) {
      console.warn("Failed to load templates:", err);
    } finally {
      setIsLoadingTemplates(false);
    }
  };

  // Fetch scheduled notifications + user auto-expiry schedules from server
  const loadScheduledList = async () => {
    setIsLoadingScheduled(true);
    try {
      const token = await getIdToken();
      const headers: Record<string, string> = token ? { Authorization: `Bearer ${token}` } : {};
      const [res, expiryRes] = await Promise.all([
        fetch("/api/notifications/scheduled", { headers }),
        fetch("/api/reminders/scheduled", { headers }),
      ]);
      const data = await res.json();
      if (data.success && Array.isArray(data.data?.scheduled)) {
        setScheduledList(data.data.scheduled);
      }
      const expiryData = await expiryRes.json().catch(() => null);
      if (expiryData?.success && Array.isArray(expiryData.data?.alerts)) {
        setExpiryAlerts(expiryData.data.alerts);
      }
    } catch (err) {
      console.warn("Failed to load scheduled notifications:", err);
    } finally {
      setIsLoadingScheduled(false);
    }
  };

  // Cancel a scheduled notification
  const handleCancelScheduled = async (id: string, e?: React.MouseEvent) => {
    e?.stopPropagation();
    if (!confirm("Are you sure you want to cancel this scheduled notification?")) return;

    try {
      const token = await getIdToken();
      const res = await fetch(`/api/notifications/scheduled?id=${encodeURIComponent(id)}`, {
        method: "DELETE",
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      const data = await res.json();
      if (data.success) {
        showToast("✅ Scheduled notification cancelled.");
        loadScheduledList();
      } else {
        alert("Failed to cancel: " + (data.error || "Unknown error"));
      }
    } catch (err: any) {
      alert("Error: " + err.message);
    }
  };

  // Trigger due scheduled notifications
  const triggerDueDispatches = async () => {
    try {
      const token = await getIdToken();
      await fetch("/api/notifications/scheduled", {
        method: "PUT",
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
    } catch {}
  };

  // Delete a broadcast from history
  const handleDeleteBroadcast = async (id: string, e?: React.MouseEvent) => {
    e?.stopPropagation();
    if (!confirm("Are you sure you want to remove this notification record from history?")) return;

    try {
      const token = await getIdToken();
      await fetch(`/api/notifications/history?id=${encodeURIComponent(id)}`, {
        method: "DELETE",
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      setBroadcastHistory((prev) => prev.filter((b) => b.id !== id));
      try {
        const localSaved: BroadcastRecord[] = JSON.parse(localStorage.getItem("zenvora_broadcast_history") || "[]");
        localStorage.setItem("zenvora_broadcast_history", JSON.stringify(localSaved.filter((b) => b.id !== id)));
      } catch {}
      showToast("Broadcast record deleted.");
    } catch {
      showToast("Failed to delete record.");
    }
  };

  // Save current form state as a reusable template
  const handleSaveAsTemplate = async () => {
    if (!newTemplateName.trim()) {
      alert("Please enter a name for the template.");
      return;
    }

    setIsSavingTemplate(true);
    try {
      const payload = {
        name: newTemplateName.trim(),
        title: title.trim(),
        body: body.trim(),
        buttonText: buttonText.trim() || undefined,
        targetUrl: targetUrl.trim() || undefined,
        targetType,
        actionType,
        tag: newTemplateTag,
      };

      const token = await getIdToken();
      const res = await fetch("/api/notifications/templates", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: JSON.stringify(payload),
      });

      const data = await res.json();
      if (res.ok && data.success) {
        const created: NotificationTemplate = data.template;
        setTemplates((prev) => [created, ...prev]);
        setShowSaveTemplateModal(false);
        setNewTemplateName("");
        showToast("Template saved to your library.");
      } else {
        alert(data.error || "Failed to save template.");
      }
    } catch (err: any) {
      alert(err.message || "Failed to save template.");
    } finally {
      setIsSavingTemplate(false);
    }
  };

  // Delete custom template
  const handleDeleteTemplate = async (templateId: string, e?: React.MouseEvent) => {
    e?.stopPropagation();
    if (templateId.startsWith("curated-")) {
      alert("Curated system templates cannot be deleted.");
      return;
    }
    if (!confirm("Are you sure you want to delete this custom template?")) return;

    try {
      const token = await getIdToken();
      await fetch(`/api/notifications/templates?id=${encodeURIComponent(templateId)}`, {
        method: "DELETE",
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      setTemplates((prev) => prev.filter((t) => t.id !== templateId));
      showToast("Template removed.");
    } catch {
      showToast("Failed to delete template.");
    }
  };

  // 1-Click "Reuse / Re-send" past notification or template into Composer
  const handleReuseNotification = (item: {
    title: string;
    body: string;
    buttonText?: string;
    targetUrl?: string;
    targetType?: string;
    actionType?: string;
  }) => {
    setTitle(item.title);
    setBody(item.body);
    setButtonText(item.buttonText || "");
    setTargetUrl(item.targetUrl || "");
    if (item.actionType && ["general", "reminder", "security", "update"].includes(item.actionType)) {
      setActionType(item.actionType as any);
    }
    if (
      item.targetType &&
      ["all", "v8_users", "inactive", "not_default_pdf", "no_permission", "rate_us_pending", "expiring_pro", "specific"].includes(
        item.targetType
      )
    ) {
      setTargetType(item.targetType as any);
    }
    setActiveTab("compose");
    showToast("Loaded into Composer. Ready to edit or re-send.");
  };

  // Filtered segments
  const v8Users = useMemo(() => {
    return users.filter((u) => {
      const v = (u.appVersion || "").toLowerCase().trim();
      return v.includes("1.0.8") || v === "8" || v.includes("v8") || (!v.includes("1.0.9") && !v.includes("v9") && v !== "9");
    });
  }, [users]);

  const guestUsers = useMemo(() => users.filter((u: any) => u.isGuest || u.authProvider === "guest"), [users]);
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
    else if (targetType === "guests") list = guestUsers;
    else if (targetType === "v8_users") list = v8Users;
    else if (targetType === "inactive") list = inactiveUsers;
    else if (targetType === "not_default_pdf") list = notDefaultPdfUsers;
    else if (targetType === "no_permission") list = noPermissionUsers;
    else if (targetType === "rate_us_pending") list = ratePendingUsers;
    else if (targetType === "expiring_pro") list = expiringProUsers;
    else if (targetType === "specific") list = users.filter((u) => selectedUserIds.includes(u.uid));

    const totalCount = list.length;
    const tokenReadyCount = list.filter((u) => Boolean(u.fcmToken)).length;
    return { totalCount, tokenReadyCount };
  }, [targetType, users, guestUsers, v8Users, inactiveUsers, notDefaultPdfUsers, noPermissionUsers, ratePendingUsers, expiringProUsers, selectedUserIds]);

  const applyPresetTemplate = (type: "v9_upgrade" | "default_pdf" | "permission" | "security" | "ai_feature" | "rate_us" | "pro_renewal") => {
    if (type === "v9_upgrade") {
      setTitle("🚀 Zenvora v9 is Live: Faster, Smarter & Zero Lag!");
      setBody("Hey {{name}}, upgrade to Version 9 now on Google Play to get instant PDF previews, improved Zen AI & lightning speed!");
      setButtonText("🚀 Update to v9");
      setTargetUrl("https://play.google.com/apps/testing/com.xpeartz.zenvora");
      setActionType("update");
      setTargetType("v8_users");
    } else if (type === "default_pdf") {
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

  const insertTag = (tagText: string) => {
    setBody((prev) => (prev.includes(tagText) ? prev : `${prev} ${tagText}`.trim()));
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
      const token = await getIdToken();
      const payload: any = {
        targetType,
        targetUserIds: selectedUserIds,
        title: title.trim(),
        body: body.trim(),
        buttonText: buttonText.trim() || undefined,
        targetUrl: targetUrl.trim() || undefined,
        imageUrl: imageUrl.trim() || undefined,
        bannerStyle: imageUrl.trim() ? bannerStyle : "standard",
        useUserNameTemplate,
        actionType,
      };

      if (isScheduled && scheduledDateTime) {
        const ts = new Date(scheduledDateTime).getTime();
        if (ts && ts > Date.now()) {
          payload.scheduledFor = ts;
        } else {
          setResultMessage({ type: "error", text: "Please pick a valid future date and time for scheduled send." });
          setIsSending(false);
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
          setResultMessage({
            type: "success",
            text: `⏰ Push successfully scheduled for ${data.scheduledDateStr || "selected time"}!`,
          });
          loadScheduledList();
        } else {
          setResultMessage({
            type: "success",
            text: data.message || `Dispatched to ${data.sentCount || 0} user(s) successfully!`,
          });
        }

        // Add to persistent history state
        const newRecord: BroadcastRecord = {
          id: Math.random().toString(36).slice(2, 9),
          title: title.trim(),
          body: body.trim(),
          buttonText: buttonText.trim() || undefined,
          targetUrl: targetUrl.trim() || undefined,
          targetType,
          actionType,
          sentCount: data.sentCount || 0,
          failedCount: data.failedCount || 0,
          totalRecipients: data.totalRecipients || 0,
          createdMillis: Date.now(),
        };

        setBroadcastHistory((prev) => [newRecord, ...prev]);

        // Backup to localStorage
        try {
          const localSaved: BroadcastRecord[] = JSON.parse(localStorage.getItem("zenvora_broadcast_history") || "[]");
          localStorage.setItem("zenvora_broadcast_history", JSON.stringify([newRecord, ...localSaved.slice(0, 49)]));
        } catch {}

        showToast("Notification successfully broadcasted.");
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

    if (userListFilter === "v8") {
      result = v8Users;
    } else if (userListFilter === "not_default_pdf") {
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
  }, [users, v8Users, userListFilter, searchUserQuery]);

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

  // Filtered broadcast history
  const filteredHistory = useMemo(() => {
    let list = broadcastHistory;
    if (historySearchQuery.trim()) {
      const q = historySearchQuery.toLowerCase().trim();
      list = list.filter((b) => b.title.toLowerCase().includes(q) || b.body.toLowerCase().includes(q));
    }
    if (historyFilterTag !== "all") {
      list = list.filter((b) => b.targetType === historyFilterTag);
    }
    return list;
  }, [broadcastHistory, historySearchQuery, historyFilterTag]);

  // Filtered templates
  const filteredTemplates = useMemo(() => {
    let list = templates;
    if (templateSearchQuery.trim()) {
      const q = templateSearchQuery.toLowerCase().trim();
      list = list.filter((t) => t.name.toLowerCase().includes(q) || t.title.toLowerCase().includes(q) || t.body.toLowerCase().includes(q));
    }
    if (templateFilterTag !== "All") {
      list = list.filter((t) => t.tag.toLowerCase() === templateFilterTag.toLowerCase());
    }
    return list;
  }, [templates, templateSearchQuery, templateFilterTag]);

  const uniqueTemplateTags = useMemo(() => {
    const set = new Set<string>(["All"]);
    templates.forEach((t) => set.add(t.tag || "Custom"));
    return Array.from(set);
  }, [templates]);

  // Render Simulated Text with Dynamic Tags
  const renderSimulatedText = (rawText: string) => {
    if (!useUserNameTemplate) return rawText;
    return rawText
      .replace(/\{\{name\}\}/gi, "Ridham")
      .replace(/\{\{credits\}\}/gi, "15")
      .replace(/\{\{tier\}\}/gi, "Pro");
  };

  return (
    <DashboardLayout
      title="Push Notification CRM & Engagement Suite"
      subtitle="Audience Segmentation, Reusable Templates, Automated Campaign Retention & Live Android Simulation"
    >
      <div className="space-y-6">
        {/* Zen AI Smart Campaign Assistant Banner */}
        <div className="p-4 rounded-2xl bg-gradient-to-r from-slate-900 via-indigo-950/40 to-slate-900 border border-indigo-500/30 flex flex-col sm:flex-row sm:items-center justify-between gap-4 shadow-xl">
          <div className="flex items-center gap-3.5">
            <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-zenvora-600 to-zenvora-cyan flex items-center justify-center text-white shadow-md shadow-cyan-500/20">
              <Sparkles className="w-5 h-5 text-amber-300" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="font-bold text-sm text-white">Zen AI Festival &amp; Campaign Copilot</span>
                <span className="text-[10px] px-2 py-0.5 rounded-full bg-cyan-500/20 text-cyan-300 font-mono">
                  Auto-Draft
                </span>
              </div>
              <p className="text-xs text-slate-400 mt-0.5">
                ધનતેરસ, દિવાળી, નવું વર્ષ કે ૭ દિવસથી ઇનએક્ટિવ યુઝર્સ માટે એક ક્લિકમાં આકર્ષક મેસેજ બનાવો
              </p>
            </div>
          </div>
          <Link
            href="/copilot"
            className="shrink-0 flex items-center gap-2 px-4 py-2.5 rounded-xl bg-gradient-to-r from-zenvora-600 to-zenvora-cyan text-white text-xs font-bold hover:opacity-90 active:scale-95 transition-all shadow-md shadow-cyan-500/20"
          >
            <span>Open AI Copilot</span>
            <ArrowRight className="w-3.5 h-3.5" />
          </Link>
        </div>

        {/* Floating Toast Notification */}
        {toastMessage && (
          <div className="fixed bottom-6 right-6 z-50 bg-slate-900 border border-cyan-500/80 text-white px-5 py-3 rounded-2xl shadow-2xl shadow-cyan-950 flex items-center gap-3 animate-in fade-in slide-in-from-bottom-3 duration-200">
            <Sparkles className="w-4 h-4 text-cyan-400" />
            <span className="text-xs font-semibold">{toastMessage}</span>
          </div>
        )}

        {/* Global SaaS Metric KPI Bar */}
        <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
          <div className="bg-slate-900/60 border border-slate-800 rounded-2xl p-4 flex items-center justify-between">
            <div>
              <div className="text-[11px] font-medium text-slate-400">Total User Base</div>
              <div className="text-xl font-bold text-white mt-0.5">{users.length}</div>
            </div>
            <div className="w-10 h-10 rounded-xl bg-blue-950/60 border border-blue-800/50 flex items-center justify-center text-blue-400">
              <Users className="w-5 h-5" />
            </div>
          </div>

          <div className="bg-slate-900/60 border border-slate-800 rounded-2xl p-4 flex items-center justify-between">
            <div>
              <div className="text-[11px] font-medium text-slate-400">Push-Ready FCM Devices</div>
              <div className="text-xl font-bold text-emerald-400 mt-0.5">
                {users.filter((u) => Boolean(u.fcmToken)).length}
              </div>
            </div>
            <div className="w-10 h-10 rounded-xl bg-emerald-950/60 border border-emerald-800/50 flex items-center justify-center text-emerald-400">
              <Bell className="w-5 h-5" />
            </div>
          </div>

          <div className="bg-slate-900/60 border border-slate-800 rounded-2xl p-4 flex items-center justify-between">
            <div>
              <div className="text-[11px] font-medium text-slate-400">Older Version (v8) Users</div>
              <div className="text-xl font-bold text-purple-400 mt-0.5">{v8Users.length}</div>
            </div>
            <div className="w-10 h-10 rounded-xl bg-purple-950/60 border border-purple-800/50 flex items-center justify-center text-purple-400">
              <Rocket className="w-5 h-5" />
            </div>
          </div>

          <div className="bg-slate-900/60 border border-slate-800 rounded-2xl p-4 flex items-center justify-between">
            <div>
              <div className="text-[11px] font-medium text-slate-400">Saved Broadcast Records</div>
              <div className="text-xl font-bold text-cyan-400 mt-0.5">{broadcastHistory.length}</div>
            </div>
            <div className="w-10 h-10 rounded-xl bg-cyan-950/60 border border-cyan-800/50 flex items-center justify-center text-cyan-400">
              <History className="w-5 h-5" />
            </div>
          </div>
        </div>

        {/* Professional Navigation Tabs */}
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-800 pb-3">
          <div className="flex items-center gap-1.5 p-1 rounded-xl bg-slate-950/80 border border-slate-800">
            <button
              onClick={() => setActiveTab("compose")}
              className={`flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-semibold transition-all ${
                activeTab === "compose"
                  ? "bg-gradient-to-r from-blue-600 to-cyan-600 text-white shadow-md shadow-cyan-900/20"
                  : "text-slate-400 hover:text-slate-200 hover:bg-slate-900/60"
              }`}
            >
              <Send className="w-3.5 h-3.5" />
              <span>Compose Campaign</span>
            </button>

            <button
              onClick={() => setActiveTab("scheduled")}
              className={`flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-semibold transition-all ${
                activeTab === "scheduled"
                  ? "bg-gradient-to-r from-blue-600 to-cyan-600 text-white shadow-md shadow-cyan-900/20"
                  : "text-slate-400 hover:text-slate-200 hover:bg-slate-900/60"
              }`}
            >
              <Clock className="w-3.5 h-3.5" />
              <span>
                Scheduled Queue ({scheduledList.filter((s) => s.status === "pending").length})
              </span>
            </button>

            <button
              onClick={() => setActiveTab("history")}
              className={`flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-semibold transition-all ${
                activeTab === "history"
                  ? "bg-gradient-to-r from-blue-600 to-cyan-600 text-white shadow-md shadow-cyan-900/20"
                  : "text-slate-400 hover:text-slate-200 hover:bg-slate-900/60"
              }`}
            >
              <History className="w-3.5 h-3.5" />
              <span>Broadcast History ({broadcastHistory.length})</span>
            </button>

            <button
              onClick={() => setActiveTab("templates")}
              className={`flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-semibold transition-all ${
                activeTab === "templates"
                  ? "bg-gradient-to-r from-blue-600 to-cyan-600 text-white shadow-md shadow-cyan-900/20"
                  : "text-slate-400 hover:text-slate-200 hover:bg-slate-900/60"
              }`}
            >
              <Bookmark className="w-3.5 h-3.5" />
              <span>Saved Templates ({templates.length})</span>
            </button>

            <button
              onClick={() => setActiveTab("analytics")}
              className={`flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-semibold transition-all ${
                activeTab === "analytics"
                  ? "bg-gradient-to-r from-blue-600 to-cyan-600 text-white shadow-md shadow-cyan-900/20"
                  : "text-slate-400 hover:text-slate-200 hover:bg-slate-900/60"
              }`}
            >
              <BarChart3 className="w-3.5 h-3.5" />
              <span>Audience Breakdown</span>
            </button>
          </div>

          {activeTab === "compose" && (
            <button
              onClick={() => {
                setNewTemplateName(title.slice(0, 30) || "My Notification Template");
                setShowSaveTemplateModal(true);
              }}
              className="flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-slate-900 border border-slate-700 hover:border-cyan-500/50 text-cyan-300 hover:text-cyan-200 text-xs font-semibold transition-all shadow-sm"
            >
              <BookmarkPlus className="w-3.5 h-3.5" />
              <span>Save Current as Template</span>
            </button>
          )}
        </div>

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
              <span>Firebase Admin Private Key: Setup Guide in Vercel</span>
            </div>
            <p className="text-xs text-amber-200/90 leading-relaxed">
              Firebase Cloud Messaging requires valid service account credentials in Vercel Environment Variables.
            </p>
            <ol className="list-decimal list-inside text-xs space-y-1.5 text-amber-100/90 pl-1">
              <li>Open your <strong>Firebase Console</strong> → Project Settings → <strong>Service Accounts</strong> → Click <strong>Generate New Private Key</strong>.</li>
              <li>Open your <strong>Vercel Dashboard</strong> → Zenvora Project → <strong>Settings</strong> → <strong>Environment Variables</strong>.</li>
              <li>Set <code>FIREBASE_CLIENT_EMAIL</code> = client_email from your JSON file.</li>
              <li>Set <code>FIREBASE_PRIVATE_KEY</code> = entire private_key string.</li>
              <li>Redeploy your Vercel project to load the new credentials.</li>
            </ol>
          </div>
        )}

        {/* TAB 1: COMPOSE CAMPAIGN */}
        {activeTab === "compose" && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            {/* Left Column (7 cols): Audience & Content Controls */}
            <div className="lg:col-span-7 space-y-6">
              {/* Step 1: Target Audience Selection */}
              <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5 shadow-xl space-y-4">
                <div className="flex items-center justify-between">
                  <label className="text-xs font-bold text-cyan-400 uppercase tracking-wider flex items-center gap-2">
                    <span className="w-5 h-5 rounded-full bg-cyan-950 border border-cyan-800 text-cyan-400 flex items-center justify-center text-[11px]">1</span>
                    Target Audience Segment
                  </label>
                  <span className="text-xs text-slate-400">
                    <strong className="text-cyan-300">{targetReach.tokenReadyCount}</strong> of {targetReach.totalCount} push-ready
                  </span>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 gap-2.5">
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
                    <div className="text-[10px] text-slate-400 mt-0.5">Entire user base</div>
                  </button>

                  <button
                    type="button"
                    onClick={() => setTargetType("guests")}
                    className={`p-3 rounded-xl border text-left transition-all ${
                      targetType === "guests"
                        ? "bg-amber-600/20 border-amber-500 text-white shadow-md shadow-amber-500/10 ring-1 ring-amber-500"
                        : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                    }`}
                  >
                    <Users className="w-4 h-4 mb-1 text-amber-400" />
                    <div className="font-semibold text-xs text-white">Guest Users ({guestUsers.length})</div>
                    <div className="text-[10px] text-amber-300/80 mt-0.5">Convert to Sign-Up</div>
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      setTargetType("v8_users");
                      applyPresetTemplate("v9_upgrade");
                    }}
                    className={`p-3 rounded-xl border text-left transition-all relative overflow-hidden ${
                      targetType === "v8_users"
                        ? "bg-purple-600/25 border-purple-400 text-white shadow-md shadow-purple-500/20 ring-1 ring-purple-400"
                        : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-purple-800/60 hover:text-slate-200"
                    }`}
                  >
                    <div className="absolute top-1 right-1 px-1.5 py-0.2 bg-purple-900/80 border border-purple-500/50 rounded text-[9px] text-purple-200 font-bold">
                      NEW
                    </div>
                    <Rocket className="w-4 h-4 mb-1 text-purple-400" />
                    <div className="font-semibold text-xs text-white">v8 Older Users ({v8Users.length})</div>
                    <div className="text-[10px] text-purple-300/80 mt-0.5">Prompt v9 Upgrade</div>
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
                    <div className="font-semibold text-xs text-white">Not Default ({notDefaultPdfUsers.length})</div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Stuck Quest 2 (+2)</div>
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
                    <div className="font-semibold text-xs text-white">In Review ({ratePendingUsers.length})</div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Awaiting verification</div>
                  </button>

                  <button
                    type="button"
                    onClick={() => setTargetType("expiring_pro")}
                    className={`p-3 rounded-xl border text-left transition-all ${
                      targetType === "expiring_pro"
                        ? "bg-pink-600/20 border-pink-500 text-white shadow-md shadow-pink-500/10 ring-1 ring-pink-500"
                        : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                    }`}
                  >
                    <Crown className="w-4 h-4 mb-1 text-pink-400" />
                    <div className="font-semibold text-xs text-white">Expiring Pro ({expiringProUsers.length})</div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Due in &le; 7d or ended</div>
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
                    <div className="font-semibold text-xs text-white">Alerts Off ({noPermissionUsers.length})</div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Stuck Quest 1 (+1)</div>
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
                    <div className="font-semibold text-xs text-white">Inactive 7d+ ({inactiveUsers.length})</div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Re-engage slipping</div>
                  </button>

                  <button
                    type="button"
                    onClick={() => setTargetType("specific")}
                    className={`p-3 rounded-xl border text-left transition-all ${
                      targetType === "specific"
                        ? "bg-cyan-600/20 border-cyan-500 text-white ring-1 ring-cyan-500"
                        : "bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                    }`}
                  >
                    <UserCheck className="w-4 h-4 mb-1 text-cyan-400" />
                    <div className="font-semibold text-xs text-white">Pick Specific ({selectedUserIds.length})</div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Custom user list</div>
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
                          onClick={() => setUserListFilter("v8")}
                          className={`px-2 py-0.5 rounded-md border ${
                            userListFilter === "v8" ? "bg-purple-950/60 border-purple-500 text-purple-300 font-semibold" : "bg-slate-900 border-slate-800 text-slate-400"
                          }`}
                        >
                          🚀 v8 Users ({v8Users.length})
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
                          ⭐ In Review ({ratePendingUsers.length})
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
                                {u.appVersion && (
                                  <span className="text-[10px] px-1.5 py-0.2 rounded bg-slate-800 text-slate-400 font-mono">
                                    v{u.appVersion}
                                  </span>
                                )}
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
                  <label className="flex items-center gap-1.5 cursor-pointer text-xs text-slate-300">
                    <input
                      type="checkbox"
                      checked={useUserNameTemplate}
                      onChange={(e) => setUseUserNameTemplate(e.target.checked)}
                      className="rounded border-slate-700 text-cyan-500 focus:ring-0 cursor-pointer"
                    />
                    <span>Auto-replace variables</span>
                  </label>
                </div>

                {/* Quick 1-Click Presets Bar */}
                <div className="flex flex-wrap items-center gap-1.5 text-xs pb-1">
                  <span className="text-slate-400 text-[11px] mr-1">Quick Presets:</span>
                  <button
                    type="button"
                    onClick={() => applyPresetTemplate("v9_upgrade")}
                    className="px-2.5 py-1 rounded-lg bg-purple-950/60 hover:bg-purple-900/80 text-purple-300 border border-purple-500/40 text-[11px] flex items-center gap-1 font-semibold transition-colors"
                  >
                    <Rocket className="w-3 h-3 text-purple-400" />
                    🚀 v9 Upgrade
                  </button>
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
                    className="px-2.5 py-1 rounded-lg bg-slate-800/80 hover:bg-slate-700 text-pink-300 border border-pink-500/30 text-[11px] flex items-center gap-1 transition-colors"
                  >
                    <Crown className="w-3 h-3 text-pink-400" />
                    👑 Pro Renewal
                  </button>
                  <button
                    type="button"
                    onClick={() => applyPresetTemplate("ai_feature")}
                    className="px-2.5 py-1 rounded-lg bg-slate-800/80 hover:bg-slate-700 text-cyan-300 border border-cyan-500/30 text-[11px] flex items-center gap-1 transition-colors"
                  >
                    <Sparkles className="w-3 h-3 text-cyan-400" />
                    🤖 Zen AI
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
                    placeholder="e.g. 🚀 Claim your +3 Free AI Credits!"
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500 transition-colors"
                  />
                </div>

                <div>
                  <div className="flex items-center justify-between mb-1.5">
                    <label className="text-xs text-slate-300 font-medium">Message Body</label>
                    <div className="flex items-center gap-1.5">
                      <span className="text-[10px] text-slate-400">Insert tag:</span>
                      <button
                        type="button"
                        onClick={() => insertTag("{{name}}")}
                        className="text-[10px] px-1.5 py-0.5 rounded bg-cyan-950/80 text-cyan-300 border border-cyan-800/70 hover:bg-cyan-900"
                      >
                        + &#123;&#123;name&#125;&#125;
                      </button>
                      <button
                        type="button"
                        onClick={() => insertTag("{{credits}}")}
                        className="text-[10px] px-1.5 py-0.5 rounded bg-blue-950/80 text-blue-300 border border-blue-800/70 hover:bg-blue-900"
                      >
                        + &#123;&#123;credits&#125;&#125;
                      </button>
                      <button
                        type="button"
                        onClick={() => insertTag("{{tier}}")}
                        className="text-[10px] px-1.5 py-0.5 rounded bg-purple-950/80 text-purple-300 border border-purple-800/70 hover:bg-purple-900"
                      >
                        + &#123;&#123;tier&#125;&#125;
                      </button>
                    </div>
                  </div>
                  <textarea
                    rows={3}
                    value={body}
                    onChange={(e) => setBody(e.target.value)}
                    placeholder="Type your push message here. Use {{name}} to dynamically insert the user's name..."
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500 resize-none transition-colors"
                  />
                  <div className="flex justify-between items-center text-[10px] text-slate-500 pt-1">
                    <span>Pro Tip: Keep under 120 characters for best heads-up visibility.</span>
                    <span className="font-mono">{body.length} characters</span>
                  </div>
                </div>

                {/* Action Button & Deep Link Grid */}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
                  <div>
                    <label className="text-xs text-slate-300 block mb-1 font-medium">Action Button Text</label>
                    <input
                      type="text"
                      value={buttonText}
                      onChange={(e) => setButtonText(e.target.value)}
                      placeholder="e.g. 🚀 Update Now or 📄 Set Default"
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
                        placeholder="e.g. zenvora://home or https://play.google.com/..."
                        className="w-full bg-slate-950 border border-slate-800 rounded-xl pl-9 pr-4 py-2.5 text-xs text-cyan-300 placeholder-slate-500 focus:outline-none focus:border-cyan-500 font-mono transition-colors"
                      />
                    </div>
                  </div>
                </div>

                {/* Quick Deep Link Shortcuts */}
                <div className="flex flex-wrap items-center gap-1.5 text-[10px] text-slate-400">
                  <span>Common Deep Links:</span>
                  <button
                    type="button"
                    onClick={() => setTargetUrl("zenvora://home")}
                    className="px-2 py-0.5 rounded bg-slate-950 border border-slate-800 text-slate-300 hover:text-cyan-300"
                  >
                    zenvora://home
                  </button>
                  <button
                    type="button"
                    onClick={() => setTargetUrl("zenvora://ai")}
                    className="px-2 py-0.5 rounded bg-slate-950 border border-slate-800 text-slate-300 hover:text-cyan-300"
                  >
                    zenvora://ai
                  </button>
                  <button
                    type="button"
                    onClick={() => setTargetUrl("zenvora://vault")}
                    className="px-2 py-0.5 rounded bg-slate-950 border border-slate-800 text-slate-300 hover:text-cyan-300"
                  >
                    zenvora://vault
                  </button>
                  <button
                    type="button"
                    onClick={() => setTargetUrl("zenvora://rate_us")}
                    className="px-2 py-0.5 rounded bg-slate-950 border border-slate-800 text-slate-300 hover:text-cyan-300"
                  >
                    zenvora://rate_us
                  </button>
                  <button
                    type="button"
                    onClick={() => setTargetUrl("https://play.google.com/apps/testing/com.xpeartz.zenvora")}
                    className="px-2 py-0.5 rounded bg-purple-950/60 border border-purple-800/50 text-purple-300 hover:text-purple-200"
                  >
                    Play Store Alpha URL
                  </button>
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

                {/* Rich Image / Banner Campaign Media */}
                <div className="pt-2 border-t border-slate-800/80 space-y-3">
                  <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                    <label className="text-xs text-slate-300 font-medium">
                      Rich Image / Banner URL (Optional — HTTPS):
                    </label>
                    <div className="flex items-center gap-1.5">
                      {(["standard", "banner", "image"] as const).map((style) => (
                        <button
                          key={style}
                          type="button"
                          onClick={() => setBannerStyle(style)}
                          className={`px-2.5 py-1 rounded-md border text-[11px] font-semibold capitalize transition-all ${
                            bannerStyle === style
                              ? "bg-cyan-950/70 border-cyan-500 text-cyan-300"
                              : "bg-slate-950/60 border-slate-800 text-slate-400 hover:text-slate-200"
                          }`}
                        >
                          {style === "banner" ? "🖼️ Wide Banner" : style === "image" ? "📸 Rich Image" : "Text Only"}
                        </button>
                      ))}
                    </div>
                  </div>
                  <input
                    type="url"
                    value={imageUrl}
                    onChange={(e) => setImageUrl(e.target.value)}
                    placeholder="https://example.com/promo-banner.jpg (displays as BigPicture in notification shade & in-app)"
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-xs text-cyan-200 placeholder-slate-500 focus:outline-none focus:border-cyan-500 font-mono transition-colors"
                  />
                </div>
              </div>
            </div>

            {/* Right Column (5 cols): Live Mobile Heads-Up Preview & Dispatch Action */}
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

                {/* Realistic Smartphone Mockup */}
                <div className="mx-auto max-w-[340px] bg-slate-950 border-4 border-slate-800 rounded-[38px] p-3 shadow-2xl relative overflow-hidden">
                  {/* Speaker notch */}
                  <div className="w-24 h-4 bg-slate-900 rounded-full mx-auto mb-3 flex items-center justify-center gap-1.5">
                    <div className="w-2.5 h-2.5 rounded-full bg-slate-950 border border-slate-800" />
                    <div className="w-8 h-1 bg-slate-800 rounded-full" />
                  </div>

                  {/* Status Bar */}
                  <div className="flex items-center justify-between text-[11px] text-slate-400 px-2 pb-2.5 font-semibold">
                    <span>9:41 AM</span>
                    <div className="flex items-center gap-1.5 text-[10px]">
                      <span>5G</span>
                      <span>100%</span>
                    </div>
                  </div>

                  {/* Floating Push Notification Card */}
                  <div className="bg-slate-900/95 border border-slate-700/80 rounded-2xl p-3.5 shadow-2xl space-y-2 backdrop-blur-md">
                    <div className="flex items-center justify-between text-[11px] text-slate-400">
                      <div className="flex items-center gap-2">
                        <div className="w-5 h-5 rounded-lg bg-gradient-to-tr from-cyan-600 to-blue-500 flex items-center justify-center text-[10px] text-white font-extrabold shadow-sm">
                          Z
                        </div>
                        <span className="font-bold text-slate-200">Zenvora</span>
                        <span className="text-[10px] text-slate-500">• now</span>
                      </div>
                      <span className="text-[10px] px-1.5 py-0.2 rounded bg-cyan-950/70 text-cyan-300 border border-cyan-800/40 capitalize">
                        {actionType}
                      </span>
                    </div>

                    <div>
                      <h4 className="text-xs font-bold text-white tracking-tight leading-snug">
                        {renderSimulatedText(title)}
                      </h4>
                      <p className="text-[11px] text-slate-300 mt-1 line-clamp-3 leading-relaxed">
                        {renderSimulatedText(body)}
                      </p>
                      {imageUrl.trim() && bannerStyle !== "standard" && (
                        <div className="mt-2 rounded-xl overflow-hidden border border-slate-700/70 bg-slate-950">
                          <img
                            src={imageUrl.trim()}
                            alt="Notification banner preview"
                            className={`w-full object-cover ${bannerStyle === "banner" ? "h-24" : "h-32"}`}
                          />
                        </div>
                      )}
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

                  {/* Phone Home Bar */}
                  <div className="w-28 h-1 bg-slate-700/60 rounded-full mx-auto mt-6 mb-1" />
                </div>

                {/* Audience Summary Card */}
                <div className="p-3.5 rounded-xl bg-slate-950/80 border border-slate-800 text-xs text-slate-400 space-y-1.5">
                  <div className="flex items-center justify-between">
                    <span>Target Audience:</span>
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

                {/* Dispatch Timing: Immediate vs Scheduled */}
                <div className="p-3.5 rounded-xl bg-slate-950 border border-slate-800 space-y-2.5">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-semibold text-slate-300 flex items-center gap-1.5">
                      <Clock className="w-3.5 h-3.5 text-cyan-400" />
                      Dispatch Timing
                    </span>
                    <span className="text-[10px] text-slate-500 font-mono">
                      {isScheduled ? "Scheduled Mode" : "Real-time Mode"}
                    </span>
                  </div>

                  <div className="grid grid-cols-2 gap-2 text-xs">
                    <button
                      type="button"
                      onClick={() => setIsScheduled(false)}
                      className={`p-2 rounded-lg border text-left transition-all ${
                        !isScheduled
                          ? "bg-cyan-950/50 border-cyan-500 text-cyan-300 font-semibold"
                          : "bg-slate-900/40 border-slate-800 text-slate-400 hover:text-slate-300"
                      }`}
                    >
                      ⚡ Immediate Send
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setIsScheduled(true);
                        if (!scheduledDateTime) {
                          const d = new Date(Date.now() + 3600000);
                          d.setMinutes(Math.ceil(d.getMinutes() / 15) * 15);
                          setScheduledDateTime(d.toISOString().slice(0, 16));
                        }
                      }}
                      className={`p-2 rounded-lg border text-left transition-all ${
                        isScheduled
                          ? "bg-purple-950/50 border-purple-500 text-purple-300 font-semibold"
                          : "bg-slate-900/40 border-slate-800 text-slate-400 hover:text-slate-300"
                      }`}
                    >
                      ⏰ Schedule Later
                    </button>
                  </div>

                  {isScheduled && (
                    <div className="pt-2 border-t border-slate-800/80 space-y-1.5">
                      <label className="text-[11px] text-slate-400 block font-medium">
                        Select Target Date &amp; Time:
                      </label>
                      <input
                        type="datetime-local"
                        value={scheduledDateTime}
                        onChange={(e) => setScheduledDateTime(e.target.value)}
                        className="w-full bg-slate-900 border border-purple-800/60 rounded-lg px-3 py-1.5 text-xs text-white focus:outline-none focus:border-purple-500 font-mono"
                      />
                      <p className="text-[10px] text-slate-500">
                        Will be automatically dispatched at the exact scheduled timestamp via background queue.
                      </p>
                    </div>
                  )}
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
                      <span>{isScheduled ? "Scheduling Notification..." : "Dispatching Broadcast..."}</span>
                    </>
                  ) : (
                    <>
                      {isScheduled ? <Clock className="w-4 h-4" /> : <Send className="w-4 h-4" />}
                      <span>
                        {isScheduled
                          ? `Schedule Push for ${scheduledDateTime ? new Date(scheduledDateTime).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" }) : "Selected Time"}`
                          : `Send Push Notification Now (${targetReach.tokenReadyCount})`}
                      </span>
                    </>
                  )}
                </Button>
              </div>
            </div>
          </div>
        )}

        {/* TAB 2: SCHEDULED NOTIFICATIONS QUEUE */}
        {activeTab === "scheduled" && (
          <div className="space-y-4">
            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-4 flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2">
                <Clock className="w-4 h-4 text-purple-400" />
                <span className="text-sm font-bold text-white">Scheduled Notification Pipeline</span>
                <span className="text-xs px-2 py-0.5 rounded-full bg-purple-950/60 border border-purple-800/50 text-purple-300 font-mono">
                  {scheduledList.filter((s) => s.status === "pending").length} Pending
                </span>
              </div>

              <div className="flex items-center gap-2">
                <Button
                  variant="outline"
                  onClick={async () => {
                    await triggerDueDispatches();
                    await loadScheduledList();
                    showToast("Checked & triggered due scheduled dispatches.");
                  }}
                  className="text-xs flex items-center gap-1.5 border-slate-800 text-slate-300 hover:bg-slate-800"
                >
                  <Zap className="w-3.5 h-3.5 text-amber-400" />
                  <span>Dispatch Due Now</span>
                </Button>

                <Button
                  variant="outline"
                  onClick={loadScheduledList}
                  disabled={isLoadingScheduled}
                  className="text-xs flex items-center gap-1.5 border-slate-800 text-slate-300"
                >
                  <RefreshCw className={`w-3.5 h-3.5 ${isLoadingScheduled ? "animate-spin" : ""}`} />
                  <span>Refresh Queue</span>
                </Button>
              </div>
            </div>

            {isLoadingScheduled ? (
              <div className="text-center py-16 bg-slate-900/40 border border-slate-800 rounded-2xl text-slate-400 flex items-center justify-center gap-2 text-xs">
                <RefreshCw className="w-4 h-4 animate-spin text-cyan-400" />
                <span>Loading scheduled dispatches...</span>
              </div>
            ) : scheduledList.length === 0 ? (
              <div className="text-center py-16 bg-slate-900/40 border border-slate-800 rounded-2xl text-slate-400 space-y-3">
                <Clock className="w-8 h-8 mx-auto text-slate-600" />
                <div className="text-sm font-semibold text-slate-300">No scheduled notifications in queue</div>
                <p className="text-xs text-slate-500 max-w-sm mx-auto">
                  When you schedule future campaigns (e.g. festivals, inactivity reminders, product announcements), they will appear here with real-time status.
                </p>
                <Button
                  variant="primary"
                  onClick={() => {
                    setIsScheduled(true);
                    setActiveTab("compose");
                  }}
                  className="text-xs font-semibold mt-2"
                >
                  Schedule New Campaign
                </Button>
              </div>
            ) : (
              <div className="space-y-3">
                {scheduledList.map((item) => {
                  const targetTime = new Date(item.scheduledFor).toLocaleString(undefined, {
                    month: "short",
                    day: "numeric",
                    year: "numeric",
                    hour: "2-digit",
                    minute: "2-digit",
                  });
                  const isPending = item.status === "pending";
                  const isSent = item.status === "sent";
                  const isCancelled = item.status === "cancelled";

                  return (
                    <div
                      key={item.id}
                      className="bg-slate-900/70 border border-slate-800 hover:border-slate-700/80 rounded-2xl p-4 transition-all shadow-lg flex flex-col md:flex-row items-start md:items-center justify-between gap-4"
                    >
                      <div className="flex-1 min-w-0 space-y-1.5">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-bold text-sm text-white truncate">{item.title}</span>
                          <span
                            className={`px-2 py-0.5 rounded-full text-[10px] font-bold uppercase tracking-wider border ${
                              isPending
                                ? "bg-amber-950/60 border-amber-800 text-amber-300"
                                : isSent
                                ? "bg-emerald-950/60 border-emerald-800 text-emerald-300"
                                : isCancelled
                                ? "bg-slate-800 border-slate-700 text-slate-400 line-through"
                                : "bg-red-950/60 border-red-800 text-red-300"
                            }`}
                          >
                            ● {item.status}
                          </span>
                          <span className="px-2 py-0.5 rounded-full bg-slate-800 border border-slate-700 text-[10px] text-cyan-300 font-mono capitalize">
                            Target: {item.targetType.replace(/_/g, " ")}
                          </span>
                        </div>

                        <p className="text-xs text-slate-300/90 line-clamp-2 leading-relaxed">
                          {item.body}
                        </p>

                        <div className="flex flex-wrap items-center gap-3 text-[11px] text-slate-400">
                          <span className="flex items-center gap-1 font-semibold text-purple-300">
                            <Clock className="w-3.5 h-3.5 text-purple-400" />
                            Scheduled for: {targetTime}
                          </span>
                          {item.buttonText && (
                            <span className="text-slate-400">
                              Button: <strong className="text-slate-200">{item.buttonText}</strong>
                            </span>
                          )}
                          {item.targetUrl && (
                            <span className="font-mono text-cyan-400/80 truncate max-w-xs">
                              {item.targetUrl}
                            </span>
                          )}
                        </div>
                      </div>

                      {/* Status / Cancel Controls */}
                      <div className="flex items-center gap-3 shrink-0 self-end md:self-center">
                        {isPending && (
                          <Button
                            variant="outline"
                            onClick={(e) => handleCancelScheduled(item.id, e)}
                            className="text-xs font-semibold flex items-center gap-1.5 border-red-800/60 hover:bg-red-950/40 text-red-300"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                            <span>Cancel Schedule</span>
                          </Button>
                        )}
                        {isSent && (
                          <div className="text-xs text-emerald-400 font-bold">
                            ✓ Dispatched ({item.sentCount || 0} sent)
                          </div>
                        )}
                        {isCancelled && (
                          <div className="text-xs text-slate-500 italic">
                            Cancelled by Admin
                          </div>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}

            {/* User Auto-Scheduled Document Expiry Reminders */}
            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-4 space-y-3 mt-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Bell className="w-4 h-4 text-amber-400" />
                  <span className="text-sm font-bold text-white">
                    Auto Document Expiry Schedules (Synced from Users)
                  </span>
                  <span className="text-xs px-2 py-0.5 rounded-full bg-amber-950/60 border border-amber-800/50 text-amber-300 font-mono">
                    {expiryAlerts.filter((a) => a.status === "scheduled").length} Upcoming
                  </span>
                </div>
                <span className="text-[11px] text-slate-400">
                  Shows exact date, message & document for every user reminder
                </span>
              </div>

              {expiryAlerts.length === 0 ? (
                <div className="text-xs text-slate-500 py-6 text-center">
                  No user expiry reminder checkpoints synced yet.
                </div>
              ) : (
                <div className="space-y-2 max-h-[420px] overflow-y-auto pr-1">
                  {expiryAlerts
                    .filter((a) => a.status !== "skipped_past")
                    .slice(0, 100)
                    .map((alert, idx) => (
                      <div
                        key={`${alert.reminderId}-${alert.daysBefore}-${idx}`}
                        className="p-3 rounded-xl bg-slate-950/80 border border-slate-800/80 flex flex-col md:flex-row md:items-center justify-between gap-3 text-xs"
                      >
                        <div className="min-w-0 space-y-1">
                          <div className="flex flex-wrap items-center gap-2">
                            <span className="font-bold text-white">{alert.title}</span>
                            <span className="px-2 py-0.5 rounded bg-slate-800 text-cyan-300 text-[10px] font-mono">
                              {alert.reminderType.replace(/_/g, " ")}
                            </span>
                            <span
                              className={`px-2 py-0.5 rounded-full text-[10px] font-bold uppercase ${
                                alert.status === "sent"
                                  ? "bg-emerald-950/70 text-emerald-300 border border-emerald-800"
                                  : "bg-cyan-950/70 text-cyan-300 border border-cyan-800"
                              }`}
                            >
                              {alert.status}
                            </span>
                          </div>
                          <p className="text-slate-300/90 text-[11px]">{alert.body}</p>
                          <div className="flex flex-wrap items-center gap-3 text-[11px] text-slate-400">
                            <span>
                              User: <strong className="text-slate-200">{alert.userName}</strong>{" "}
                              {alert.userEmail ? `(${alert.userEmail})` : ""}
                            </span>
                            <span>
                              For: <strong className="text-amber-300">{alert.documentTitle}</strong> (Expires{" "}
                              {alert.expiryDateFormatted})
                            </span>
                          </div>
                        </div>

                        <div className="shrink-0 text-right">
                          <div className="text-[11px] font-mono font-semibold text-purple-300 flex items-center gap-1 justify-end">
                            <Clock className="w-3.5 h-3.5 text-purple-400" />
                            {alert.scheduledDateStr}
                          </div>
                          <div className="text-[10px] text-slate-500 mt-0.5">
                            {alert.daysBefore === 0 ? "Expiry Day" : `${alert.daysBefore} days before expiry`}
                          </div>
                        </div>
                      </div>
                    ))}
                </div>
              )}
            </div>
          </div>
        )}

        {/* TAB 2: SENT BROADCAST HISTORY */}
        {activeTab === "history" && (
          <div className="space-y-4">
            {/* Search & Filter Header */}
            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-4 flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2">
                <div className="relative">
                  <Search className="w-4 h-4 absolute left-3 top-2.5 text-slate-500" />
                  <input
                    type="text"
                    value={historySearchQuery}
                    onChange={(e) => setHistorySearchQuery(e.target.value)}
                    placeholder="Search past dispatches..."
                    className="w-64 bg-slate-950 border border-slate-800 rounded-xl pl-9 pr-4 py-2 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <select
                  value={historyFilterTag}
                  onChange={(e) => setHistoryFilterTag(e.target.value)}
                  className="bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-slate-300 focus:outline-none focus:border-cyan-500"
                >
                  <option value="all">All Audiences</option>
                  <option value="all_users">All Users</option>
                  <option value="v8_users">v8 Older Users</option>
                  <option value="not_default_pdf">Not Default PDF</option>
                  <option value="rate_us_pending">Rate Us Pending</option>
                  <option value="expiring_pro">Expiring Pro</option>
                  <option value="inactive">Inactive</option>
                </select>
              </div>

              <div className="flex items-center gap-2">
                <Button
                  variant="outline"
                  onClick={loadHistory}
                  disabled={isLoadingHistory}
                  className="text-xs flex items-center gap-1.5 border-slate-800 text-slate-300"
                >
                  <RefreshCw className={`w-3.5 h-3.5 ${isLoadingHistory ? "animate-spin" : ""}`} />
                  <span>Refresh History</span>
                </Button>
              </div>
            </div>

            {/* Broadcasts List */}
            {isLoadingHistory ? (
              <div className="text-center py-16 bg-slate-900/40 border border-slate-800 rounded-2xl text-slate-400 flex items-center justify-center gap-2 text-xs">
                <RefreshCw className="w-4 h-4 animate-spin text-cyan-400" />
                <span>Loading broadcast records from Firestore...</span>
              </div>
            ) : filteredHistory.length === 0 ? (
              <div className="text-center py-16 bg-slate-900/40 border border-slate-800 rounded-2xl text-slate-400 space-y-3">
                <History className="w-8 h-8 mx-auto text-slate-600" />
                <div className="text-sm font-semibold text-slate-300">No past broadcasts found</div>
                <p className="text-xs text-slate-500 max-w-sm mx-auto">
                  Every push notification you dispatch is automatically logged here so you never have to re-type it.
                </p>
                <Button
                  variant="primary"
                  onClick={() => setActiveTab("compose")}
                  className="text-xs font-semibold mt-2"
                >
                  Create First Broadcast
                </Button>
              </div>
            ) : (
              <div className="space-y-3">
                {filteredHistory.map((item) => {
                  const dateStr = new Date(item.createdMillis).toLocaleDateString(undefined, {
                    month: "short",
                    day: "numeric",
                    year: "numeric",
                    hour: "2-digit",
                    minute: "2-digit",
                  });

                  return (
                    <div
                      key={item.id}
                      className="bg-slate-900/70 border border-slate-800 hover:border-slate-700/80 rounded-2xl p-4 transition-all shadow-lg flex flex-col md:flex-row items-start md:items-center justify-between gap-4"
                    >
                      <div className="flex-1 min-w-0 space-y-1.5">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-bold text-sm text-white truncate">{item.title}</span>
                          <span className="px-2 py-0.5 rounded-full bg-slate-800 border border-slate-700 text-[10px] text-cyan-300 font-mono capitalize">
                            {item.targetType.replace(/_/g, " ")}
                          </span>
                          <span className="px-2 py-0.5 rounded-full bg-slate-800/60 text-[10px] text-slate-400">
                            {item.actionType}
                          </span>
                        </div>

                        <p className="text-xs text-slate-300/90 line-clamp-2 leading-relaxed">
                          {item.body}
                        </p>

                        <div className="flex flex-wrap items-center gap-3 text-[11px] text-slate-500">
                          <span>{dateStr}</span>
                          {item.buttonText && (
                            <span className="text-slate-400">
                              Button: <strong className="text-slate-200">{item.buttonText}</strong>
                            </span>
                          )}
                          {item.targetUrl && (
                            <span className="font-mono text-cyan-400/80 truncate max-w-xs">
                              {item.targetUrl}
                            </span>
                          )}
                        </div>
                      </div>

                      {/* Delivery Stats & Action Buttons */}
                      <div className="flex items-center gap-3 shrink-0 self-end md:self-center">
                        <div className="text-right pr-2 border-r border-slate-800">
                          <div className="text-xs font-bold text-emerald-400">
                            ✓ {item.sentCount} sent
                          </div>
                          {Boolean(item.failedCount) && item.failedCount! > 0 && (
                            <div className="text-[10px] text-red-400 font-medium">
                              ✕ {item.failedCount} failed
                            </div>
                          )}
                        </div>

                        {/* 1-Click Reuse Button */}
                        <Button
                          variant="outline"
                          onClick={() => handleReuseNotification(item)}
                          className="text-xs font-semibold flex items-center gap-1.5 bg-cyan-950/40 border-cyan-800/60 hover:bg-cyan-900/60 text-cyan-300"
                        >
                          <Copy className="w-3.5 h-3.5" />
                          <span>Reuse in Composer</span>
                        </Button>

                        <button
                          onClick={(e) => handleDeleteBroadcast(item.id, e)}
                          className="p-2 rounded-xl text-slate-500 hover:text-red-400 hover:bg-red-950/30 transition-colors"
                          title="Delete from history"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* TAB 3: SAVED TEMPLATES LIBRARY */}
        {activeTab === "templates" && (
          <div className="space-y-4">
            {/* Template Header & Filter Bar */}
            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-4 flex flex-wrap items-center justify-between gap-3">
              <div className="flex flex-wrap items-center gap-2">
                <div className="relative">
                  <Search className="w-4 h-4 absolute left-3 top-2.5 text-slate-500" />
                  <input
                    type="text"
                    value={templateSearchQuery}
                    onChange={(e) => setTemplateSearchQuery(e.target.value)}
                    placeholder="Search templates..."
                    className="w-56 bg-slate-950 border border-slate-800 rounded-xl pl-9 pr-4 py-2 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <div className="flex items-center gap-1">
                  {uniqueTemplateTags.map((tag) => (
                    <button
                      key={tag}
                      onClick={() => setTemplateFilterTag(tag)}
                      className={`px-3 py-1.5 rounded-xl text-xs font-semibold transition-all border ${
                        templateFilterTag === tag
                          ? "bg-cyan-600/20 border-cyan-500 text-cyan-300"
                          : "bg-slate-950 border-slate-800 text-slate-400 hover:text-slate-200"
                      }`}
                    >
                      {tag}
                    </button>
                  ))}
                </div>
              </div>

              <div className="flex items-center gap-2">
                <Button
                  variant="primary"
                  onClick={() => {
                    setNewTemplateName("Custom Notification Template");
                    setShowSaveTemplateModal(true);
                  }}
                  className="text-xs font-semibold flex items-center gap-1.5"
                >
                  <BookmarkPlus className="w-3.5 h-3.5" />
                  <span>New Template</span>
                </Button>
              </div>
            </div>

            {/* Templates Grid */}
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
              {filteredTemplates.map((template) => (
                <div
                  key={template.id}
                  className="bg-slate-900/70 border border-slate-800 hover:border-slate-700 rounded-2xl p-5 shadow-xl flex flex-col justify-between space-y-4 group transition-all"
                >
                  <div className="space-y-2.5">
                    <div className="flex items-center justify-between">
                      <span className="text-[10px] px-2 py-0.5 rounded-full bg-slate-800 border border-slate-700 text-cyan-300 font-semibold uppercase">
                        {template.tag}
                      </span>
                      {!template.id.startsWith("curated-") && (
                        <button
                          onClick={(e) => handleDeleteTemplate(template.id, e)}
                          className="text-slate-500 hover:text-red-400 transition-colors"
                          title="Delete template"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      )}
                    </div>

                    <h4 className="font-bold text-sm text-white group-hover:text-cyan-300 transition-colors">
                      {template.name}
                    </h4>

                    <div className="p-2.5 rounded-xl bg-slate-950/80 border border-slate-800/80 space-y-1">
                      <div className="text-xs font-semibold text-slate-200 truncate">{template.title}</div>
                      <p className="text-[11px] text-slate-400 line-clamp-2 leading-relaxed">
                        {template.body}
                      </p>
                    </div>

                    <div className="space-y-1 text-[11px] text-slate-400">
                      {template.buttonText && (
                        <div>
                          Button: <span className="text-slate-200 font-medium">{template.buttonText}</span>
                        </div>
                      )}
                      {template.targetUrl && (
                        <div className="font-mono text-cyan-400/80 text-[10px] truncate">
                          {template.targetUrl}
                        </div>
                      )}
                    </div>
                  </div>

                  <Button
                    variant="primary"
                    onClick={() => handleReuseNotification(template)}
                    className="w-full flex items-center justify-center gap-1.5 text-xs py-2 bg-slate-800 hover:bg-cyan-600 text-white font-semibold rounded-xl transition-all"
                  >
                    <Rocket className="w-3.5 h-3.5" />
                    <span>Use This Template</span>
                  </Button>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* TAB 4: AUDIENCE BREAKDOWN & ANALYTICS */}
        {activeTab === "analytics" && (
          <div className="space-y-6">
            <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
              {/* Card 1: Version Distribution */}
              <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5 shadow-xl space-y-4">
                <div className="flex items-center justify-between">
                  <h4 className="font-bold text-sm text-white flex items-center gap-2">
                    <Rocket className="w-4 h-4 text-purple-400" />
                    App Version Rollout
                  </h4>
                  <span className="text-xs text-slate-400">{users.length} total</span>
                </div>

                <div className="space-y-3">
                  <div>
                    <div className="flex justify-between text-xs mb-1">
                      <span className="text-purple-300 font-semibold">Older / v8 Users</span>
                      <span className="text-white font-mono">{v8Users.length}</span>
                    </div>
                    <div className="w-full h-2 rounded-full bg-slate-950 overflow-hidden">
                      <div
                        className="h-full bg-gradient-to-r from-purple-600 to-pink-500 rounded-full"
                        style={{ width: `${users.length ? (v8Users.length / users.length) * 100 : 0}%` }}
                      />
                    </div>
                  </div>

                  <div>
                    <div className="flex justify-between text-xs mb-1">
                      <span className="text-cyan-300 font-semibold">Version 9 Users (Up to Date)</span>
                      <span className="text-white font-mono">{users.length - v8Users.length}</span>
                    </div>
                    <div className="w-full h-2 rounded-full bg-slate-950 overflow-hidden">
                      <div
                        className="h-full bg-gradient-to-r from-cyan-500 to-blue-500 rounded-full"
                        style={{ width: `${users.length ? ((users.length - v8Users.length) / users.length) * 100 : 0}%` }}
                      />
                    </div>
                  </div>
                </div>

                <Button
                  variant="outline"
                  onClick={() => {
                    setTargetType("v8_users");
                    applyPresetTemplate("v9_upgrade");
                    setActiveTab("compose");
                  }}
                  className="w-full text-xs font-semibold border-purple-800 text-purple-300 hover:bg-purple-950/40"
                >
                  Target Older v8 Users ({v8Users.length})
                </Button>
              </div>

              {/* Card 2: Quest Funnel Status */}
              <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5 shadow-xl space-y-4">
                <div className="flex items-center justify-between">
                  <h4 className="font-bold text-sm text-white flex items-center gap-2">
                    <Zap className="w-4 h-4 text-amber-400" />
                    Quest Progression Funnel
                  </h4>
                  <span className="text-xs text-slate-400">Onboarding</span>
                </div>

                <div className="space-y-3 text-xs">
                  <div className="flex items-center justify-between p-2 rounded-xl bg-slate-950/60 border border-slate-800">
                    <span className="text-slate-300">Default PDF Viewer Stuck:</span>
                    <span className="font-bold text-amber-400">{notDefaultPdfUsers.length}</span>
                  </div>

                  <div className="flex items-center justify-between p-2 rounded-xl bg-slate-950/60 border border-slate-800">
                    <span className="text-slate-300">Play Store Review In-Review:</span>
                    <span className="font-bold text-yellow-400">{ratePendingUsers.length}</span>
                  </div>

                  <div className="flex items-center justify-between p-2 rounded-xl bg-slate-950/60 border border-slate-800">
                    <span className="text-slate-300">Push Notifications Blocked:</span>
                    <span className="font-bold text-rose-400">{noPermissionUsers.length}</span>
                  </div>
                </div>

                <Button
                  variant="outline"
                  onClick={() => {
                    setTargetType("not_default_pdf");
                    applyPresetTemplate("default_pdf");
                    setActiveTab("compose");
                  }}
                  className="w-full text-xs font-semibold border-amber-800 text-amber-300 hover:bg-amber-950/40"
                >
                  Nudge Default PDF Stuck ({notDefaultPdfUsers.length})
                </Button>
              </div>

              {/* Card 3: FCM Push Readiness */}
              <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-5 shadow-xl space-y-4">
                <div className="flex items-center justify-between">
                  <h4 className="font-bold text-sm text-white flex items-center gap-2">
                    <Bell className="w-4 h-4 text-emerald-400" />
                    Push Token Reachability
                  </h4>
                  <span className="text-xs text-slate-400">FCM Health</span>
                </div>

                <div className="space-y-2.5">
                  <div className="text-3xl font-extrabold text-emerald-400">
                    {users.length ? Math.round((users.filter((u) => Boolean(u.fcmToken)).length / users.length) * 100) : 0}%
                  </div>
                  <p className="text-xs text-slate-400 leading-relaxed">
                    of your total registered user base has an active FCM registration token ready to receive instant push alerts.
                  </p>
                </div>

                <Button
                  variant="outline"
                  onClick={() => {
                    setTargetType("all");
                    setActiveTab("compose");
                  }}
                  className="w-full text-xs font-semibold border-emerald-800 text-emerald-300 hover:bg-emerald-950/40"
                >
                  Broadcast to All ({users.filter((u) => Boolean(u.fcmToken)).length} tokens)
                </Button>
              </div>
            </div>
          </div>
        )}

        {/* Save Current as Template Modal */}
        {showSaveTemplateModal && (
          <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
            <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 max-w-md w-full space-y-4 shadow-2xl">
              <div className="flex items-center justify-between border-b border-slate-800 pb-3">
                <h3 className="text-sm font-bold text-white flex items-center gap-2">
                  <BookmarkPlus className="w-4 h-4 text-cyan-400" />
                  Save as Reusable Template
                </h3>
                <button
                  onClick={() => setShowSaveTemplateModal(false)}
                  className="text-slate-500 hover:text-slate-300 text-sm font-bold"
                >
                  ✕
                </button>
              </div>

              <div className="space-y-3">
                <div>
                  <label className="text-xs text-slate-300 block mb-1 font-medium">Template Name</label>
                  <input
                    type="text"
                    value={newTemplateName}
                    onChange={(e) => setNewTemplateName(e.target.value)}
                    placeholder="e.g. Version 9 Upgrade Announcement"
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <div>
                  <label className="text-xs text-slate-300 block mb-1 font-medium">Category Tag</label>
                  <select
                    value={newTemplateTag}
                    onChange={(e) => setNewTemplateTag(e.target.value)}
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2 text-xs text-white focus:outline-none focus:border-cyan-500"
                  >
                    <option value="Custom">Custom</option>
                    <option value="Upgrades">Upgrades</option>
                    <option value="Quests">Quests</option>
                    <option value="Retention">Retention</option>
                    <option value="Promotional">Promotional</option>
                    <option value="Urgent">Urgent</option>
                  </select>
                </div>

                <div className="p-3 rounded-xl bg-slate-950/80 border border-slate-800/80 space-y-1 text-xs">
                  <div className="text-slate-400 font-medium">Will save the following:</div>
                  <div className="text-slate-200 font-semibold truncate">Title: {title}</div>
                  <div className="text-slate-400 truncate">Deep Link: {targetUrl || "None"}</div>
                </div>
              </div>

              <div className="flex items-center justify-end gap-2 pt-2">
                <Button
                  variant="outline"
                  onClick={() => setShowSaveTemplateModal(false)}
                  className="text-xs"
                >
                  Cancel
                </Button>
                <Button
                  variant="primary"
                  onClick={handleSaveAsTemplate}
                  disabled={isSavingTemplate}
                  className="text-xs font-semibold flex items-center gap-1.5"
                >
                  {isSavingTemplate && <RefreshCw className="w-3.5 h-3.5 animate-spin" />}
                  <span>Save Template</span>
                </Button>
              </div>
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
}
