"use client";

import React, { useState, useEffect, useRef } from "react";
import {
  Sparkles,
  Send,
  Bot,
  User,
  Check,
  X,
  Bell,
  Calendar,
  Clock,
  ArrowRight,
  RefreshCw,
  BarChart3,
  CheckCircle2,
  AlertCircle,
  ExternalLink,
  ChevronRight,
  Edit3,
  Layers,
  Smartphone,
  Shield,
  Zap,
  Trash2,
  Mail,
  UserCheck,
} from "lucide-react";
import {
  getCachedUsers,
  UserTelemetryItem,
  UsersSummary,
  loadUserTelemetry,
} from "../../lib/services/user-telemetry-store";
import { useAuth } from "../../lib/auth/auth-context";

interface NotificationDraft {
  title: string;
  body: string;
  targetType: string;
  targetUserIds?: string[];
  targetUserEmail?: string;
  targetUserName?: string;
  buttonText?: string;
  targetUrl?: string;
  suggestedTime?: string;
}

interface AnalyticsDigest {
  headline: string;
  kpis: Array<{ label: string; value: string; status: "positive" | "neutral" | "warning" }>;
  highlights: string[];
  actionableRecommendations: string[];
}

interface ChatMessage {
  id: string;
  role: "user" | "assistant";
  content: string;
  action?: "PROPOSE_NOTIFICATION" | "ANALYTICS_DIGEST" | "CHAT";
  notification?: NotificationDraft | null;
  analyticsSummary?: AnalyticsDigest | null;
  timestamp: number;
}

const STORAGE_KEY = "zenvora_copilot_chat_history_v2";

const DEFAULT_WELCOME_MSG: ChatMessage = {
  id: "welcome-1",
  role: "assistant",
  content:
    "Hello! I am your Zenvora Executive AI Copilot. I have full real-time access to all user metrics, inactive users, storage stats, and registered user accounts. You can ask me to draft English/Hinglish push notifications, message specific users by their Gmail address, or analyze app growth. How can I help you today?",
  timestamp: Date.now(),
};

const QUICK_PROMPTS = [
  { label: "🚗 Expiring Car Insurance (Acko Deal)", text: "Check users whose car or bike insurance is expiring soon and draft an ACKO partner insurance discount push notification." },
  { label: "🪪 Expiring Driving Licenses & Passports", text: "Identify users with upcoming Driving License or Passport expiries and prepare an official renewal alert." },
  { label: "📄 Default PDF Quest Push (+2 Credits)", text: "Draft a high-converting notification for users who haven't set Zenvora as their default PDF viewer offering +2 AI credits." },
  { label: "💤 Re-engage Inactive Users (7d+)", text: "Draft an engaging English push notification for all users who have been inactive for 7+ days to bring them back." },
  { label: "✉️ Message User by Gmail", text: "I want to send a notification to a specific user. Check their details and prepare a message." },
  { label: "👑 Pro Upgrade Offer (Launch VIP)", text: "Create an urgent English notification letting users know about the Founder VIP Pro tier before paid subscriptions go live." },
];

export function AdminAiCopilotModal() {
  const [isOpen, setIsOpen] = useState(false);
  const [input, setInput] = useState("");
  const [isSending, setIsSending] = useState(false);

  // Initialize messages with persistent storage
  const [messages, setMessages] = useState<ChatMessage[]>(() => {
    if (typeof window !== "undefined") {
      try {
        const saved = localStorage.getItem(STORAGE_KEY);
        if (saved) {
          const parsed = JSON.parse(saved);
          if (Array.isArray(parsed) && parsed.length > 0) {
            return parsed;
          }
        }
      } catch {}
    }
    return [DEFAULT_WELCOME_MSG];
  });

  // Dispatch state for notification card
  const [dispatchStatus, setDispatchStatus] = useState<{
    [messageId: string]: { status: "idle" | "sending" | "success" | "error"; message?: string; count?: number };
  }>({});

  // Editing state for notification cards
  const [editingDraft, setEditingDraft] = useState<{ [messageId: string]: NotificationDraft }>({});

  // Scheduling state
  const [schedulingMsgId, setSchedulingMsgId] = useState<string | null>(null);
  const [scheduledDateTime, setScheduledDateTime] = useState<string>("");

  const messagesEndRef = useRef<HTMLDivElement>(null);
  const { getIdToken } = useAuth();

  // Save messages to localStorage
  useEffect(() => {
    if (typeof window !== "undefined" && messages.length > 0) {
      try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(messages.slice(-30)));
      } catch {}
    }
  }, [messages]);

  useEffect(() => {
    if (isOpen) {
      messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
    }
  }, [messages, isOpen]);

  const handleClearChat = () => {
    setMessages([DEFAULT_WELCOME_MSG]);
    if (typeof window !== "undefined") {
      localStorage.removeItem(STORAGE_KEY);
    }
  };

  // Gather current telemetry snapshot
  const gatherTelemetryContext = () => {
    const { users = [] } = getCachedUsers();
    const now = Date.now();
    const sevenDaysMs = 7 * 24 * 60 * 60 * 1000;
    const startOfToday = new Date().setHours(0, 0, 0, 0);

    const activeToday = users.filter((u) => (u.lastActiveAt || 0) >= startOfToday).length;
    const newUsersToday = users.filter((u) => (u.createdAt || 0) >= startOfToday).length;
    const inactiveSevenDays = users.filter((u) => now - (u.lastActiveAt || 0) >= sevenDaysMs).length;

    const totalDocs = users.reduce((acc, u) => acc + (u.totalDocumentsCount || 0), 0);
    const totalStorage = users.reduce((acc, u) => acc + (u.storageUsedBytes || 0), 0);
    const totalScans = users.reduce((acc, u) => acc + (u.scannedDocsCount || 0), 0);
    const totalOcr = users.reduce((acc, u) => acc + (u.ocrSuccessCount || 0), 0);
    const totalZenAiQuestions = users.reduce((acc, u) => acc + (u.zenAiQuestionsCount || 0), 0);

    const stuckStep1 = users.filter((u) => u.hasNotificationPermission !== true && u.questNotificationClaimed !== true).length;
    const stuckStep2 = users.filter((u) => u.isDefaultPdfViewer !== true && u.questDefaultPdfClaimed !== true).length;
    const stuckStep3 = users.filter((u) => u.questRateUsClaimed !== true).length;
    const pendingReview = users.filter((u) => u.questRateUsStatus === "PENDING_REVIEW").length;

    const activeSubscribers = users.filter((u) => u.isPremium || u.subscriptionStatus === "active").length;

    const expiringRemindersList: Array<{
      uid: string;
      userName: string;
      documentTitle: string;
      reminderType: string;
      expiryDateFormatted: string;
      daysRemaining: number;
    }> = [];

    users.forEach((u) => {
      const reminders = (u as any).activeReminders;
      if (reminders && Array.isArray(reminders)) {
        reminders.forEach((r: any) => {
          const expTs = Number(r.expiryTimestamp || 0);
          if (expTs > 0) {
            const daysRemaining = Math.ceil((expTs - now) / (1000 * 60 * 60 * 24));
            expiringRemindersList.push({
              uid: u.uid,
              userName: u.name,
              documentTitle: r.documentTitle || "Untitled Document",
              reminderType: r.reminderType || "CUSTOM",
              expiryDateFormatted: r.expiryDateFormatted || new Date(expTs).toLocaleDateString(),
              daysRemaining,
            });
          }
        });
      }
    });

    expiringRemindersList.sort((a, b) => a.daysRemaining - b.daysRemaining);

    const remindersExpiringWeek = expiringRemindersList.filter((r) => r.daysRemaining >= 0 && r.daysRemaining <= 7).length;
    const remindersExpired = expiringRemindersList.filter((r) => r.daysRemaining < 0).length;

    return {
      totalUsers: users.length,
      activeToday,
      newUsersToday,
      totalDocuments: totalDocs,
      totalStorageBytes: totalStorage,
      totalScans,
      totalOcr,
      totalZenAiQuestions,
      inactiveSevenDaysCount: inactiveSevenDays,
      stuckStep1Count: stuckStep1,
      stuckStep2Count: stuckStep2,
      stuckStep3Count: stuckStep3,
      pendingReviewCount: pendingReview,
      activeSubscribers,
      totalSubscribers: activeSubscribers,
      activeRemindersCount: expiringRemindersList.length,
      remindersExpiringWeek,
      remindersExpired,
      expiringRemindersList: expiringRemindersList.slice(0, 30),
    };
  };

  const handleSendMessage = async (customPrompt?: string) => {
    const textToSend = (customPrompt || input).trim();
    if (!textToSend || isSending) return;

    setInput("");
    const userMsgId = `user-${Date.now()}`;
    const newMsg: ChatMessage = {
      id: userMsgId,
      role: "user",
      content: textToSend,
      timestamp: Date.now(),
    };

    const updatedMessages = [...messages, newMsg];
    setMessages(updatedMessages);
    setIsSending(true);

    try {
      const telemetryContext = gatherTelemetryContext();
      const { users = [] } = getCachedUsers();
      const now = Date.now();

      const userDirectorySummary = users.slice(0, 50).map((u) => ({
        uid: u.uid,
        name: u.name,
        email: u.email,
        phoneNumber: u.phoneNumber,
        isPremium: Boolean(u.isPremium),
        lastActiveDaysAgo: u.lastActiveAt ? Math.floor((now - u.lastActiveAt) / (24 * 3600 * 1000)) : 999,
        docsCount: u.totalDocumentsCount || 0,
        hasFcmToken: Boolean(u.fcmToken),
      }));

      const token = await getIdToken();

      const response = await fetch("/api/ai/copilot", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: JSON.stringify({
          prompt: textToSend,
          history: updatedMessages.map((m) => ({ role: m.role, content: m.content })),
          telemetryContext,
          userDirectorySummary,
        }),
      });

      const resData = await response.json();

      if (response.ok && resData.success && resData.data) {
        const assistantMsgId = `asst-${Date.now()}`;
        const replyPayload = resData.data;

        const assistantMsg: ChatMessage = {
          id: assistantMsgId,
          role: "assistant",
          content: replyPayload.reply || "Done.",
          action: replyPayload.action || "CHAT",
          notification: replyPayload.notification || null,
          analyticsSummary: replyPayload.analyticsSummary || null,
          timestamp: Date.now(),
        };

        if (replyPayload.notification) {
          setEditingDraft((prev) => ({
            ...prev,
            [assistantMsgId]: { ...replyPayload.notification },
          }));
        }

        setMessages((prev) => [...prev, assistantMsg]);
      } else {
        const errMsg = resData.error || "Could not connect to AI Copilot.";
        setMessages((prev) => [
          ...prev,
          {
            id: `err-${Date.now()}`,
            role: "assistant",
            content: `❌ Error: ${errMsg}`,
            timestamp: Date.now(),
          },
        ]);
      }
    } catch (err: any) {
      setMessages((prev) => [
        ...prev,
        {
          id: `err-${Date.now()}`,
          role: "assistant",
          content: `❌ Request failed: ${err.message || "Network error"}`,
          timestamp: Date.now(),
        },
      ]);
    } finally {
      setIsSending(false);
    }
  };

  const handleConfirmAndSend = async (messageId: string, scheduledForTimestamp?: number) => {
    const draft = editingDraft[messageId];
    if (!draft) return;

    setDispatchStatus((prev) => ({
      ...prev,
      [messageId]: { status: "sending" },
    }));

    try {
      const token = await getIdToken();
      const payload: any = {
        title: draft.title,
        body: draft.body,
        targetType: draft.targetType || "all",
        targetUserIds: draft.targetUserIds || undefined,
        buttonText: draft.buttonText || undefined,
        targetUrl: draft.targetUrl || undefined,
        useUserNameTemplate: true,
      };

      if (scheduledForTimestamp && scheduledForTimestamp > Date.now()) {
        payload.scheduledFor = scheduledForTimestamp;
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
          setDispatchStatus((prev) => ({
            ...prev,
            [messageId]: {
              status: "success",
              message: `⏰ Notification successfully scheduled for ${data.scheduledDateStr || "selected time"}!`,
            },
          }));
        } else {
          setDispatchStatus((prev) => ({
            ...prev,
            [messageId]: {
              status: "success",
              message: `🚀 Dispatched successfully to ${data.sentCount || 0} user(s)!`,
              count: data.sentCount,
            },
          }));
        }
        setSchedulingMsgId(null);
      } else {
        setDispatchStatus((prev) => ({
          ...prev,
          [messageId]: {
            status: "error",
            message: data.error || "Failed to dispatch notification.",
          },
        }));
      }
    } catch (err: any) {
      setDispatchStatus((prev) => ({
        ...prev,
        [messageId]: {
          status: "error",
          message: err.message || "Network error.",
        },
      }));
    }
  };

  return (
    <>
      {/* Floating Trigger Button in Admin Header / Layout */}
      <button
        onClick={() => setIsOpen(true)}
        className="fixed bottom-6 right-6 z-40 flex items-center gap-2.5 px-4 py-3 rounded-full bg-gradient-to-r from-violet-600 via-indigo-600 to-cyan-500 hover:from-violet-500 hover:to-cyan-400 text-white font-bold text-sm shadow-2xl shadow-indigo-500/40 border border-white/20 active:scale-95 transition-all cursor-pointer group"
        aria-label="Open AI Copilot"
      >
        <span className="relative flex h-2.5 w-2.5">
          <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-cyan-300 opacity-75" />
          <span className="relative inline-flex rounded-full h-2.5 w-2.5 bg-cyan-400" />
        </span>
        <Sparkles className="w-4 h-4 text-cyan-200 group-hover:rotate-12 transition-transform" />
        <span className="tracking-wide">AI Copilot</span>
      </button>

      {/* Slide-over / Modal Container */}
      {isOpen && (
        <div className="fixed inset-0 z-50 flex justify-end bg-slate-950/60 backdrop-blur-xs transition-opacity animate-fade-in">
          <div
            className="w-full max-w-xl h-full bg-slate-900 border-l border-slate-800 shadow-2xl flex flex-col justify-between overflow-hidden relative"
            role="dialog"
            aria-modal="true"
          >
            {/* Header */}
            <div className="px-5 py-4 border-b border-slate-800 bg-slate-950/60 flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-violet-600 to-cyan-500 flex items-center justify-center shadow-lg shadow-indigo-500/20">
                  <Bot className="w-5 h-5 text-white" />
                </div>
                <div>
                  <div className="flex items-center gap-2">
                    <h2 className="font-bold text-white text-sm">Zenvora AI Operations Copilot</h2>
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-extrabold uppercase tracking-wider bg-emerald-500/20 text-emerald-400 border border-emerald-500/30">
                      Live
                    </span>
                  </div>
                  <p className="text-xs text-slate-400">Full telemetry context & targeted push engine</p>
                </div>
              </div>

              <div className="flex items-center gap-1.5">
                <button
                  onClick={handleClearChat}
                  title="Clear chat history"
                  className="p-2 rounded-lg text-slate-400 hover:text-rose-400 hover:bg-slate-800 transition-colors"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
                <button
                  onClick={() => setIsOpen(false)}
                  className="p-2 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>
            </div>

            {/* Quick Prompts Bar */}
            <div className="px-5 py-2.5 bg-slate-950/40 border-b border-slate-800/80 overflow-x-auto scrollbar-none flex items-center gap-2 shrink-0">
              {QUICK_PROMPTS.map((qp, idx) => (
                <button
                  key={idx}
                  disabled={isSending}
                  onClick={() => handleSendMessage(qp.text)}
                  className="shrink-0 px-3 py-1.5 rounded-full text-xs font-medium bg-slate-800/80 hover:bg-indigo-600/30 hover:border-indigo-500/50 text-slate-300 hover:text-white border border-slate-700/60 transition-all active:scale-95 text-left"
                >
                  {qp.label}
                </button>
              ))}
            </div>

            {/* Messages Scroll Area */}
            <div className="flex-1 overflow-y-auto p-5 space-y-4">
              {messages.map((msg) => {
                const isAssistant = msg.role === "assistant";
                const draft = editingDraft[msg.id] || msg.notification;
                const dStatus = dispatchStatus[msg.id];
                const isScheduling = schedulingMsgId === msg.id;

                return (
                  <div
                    key={msg.id}
                    className={`flex gap-3 ${isAssistant ? "items-start" : "items-start flex-row-reverse"}`}
                  >
                    <div
                      className={`w-7 h-7 rounded-lg shrink-0 flex items-center justify-center text-xs ${
                        isAssistant
                          ? "bg-violet-600/30 text-violet-300 border border-violet-500/40"
                          : "bg-cyan-600/30 text-cyan-300 border border-cyan-500/40"
                      }`}
                    >
                      {isAssistant ? <Bot className="w-4 h-4" /> : <User className="w-4 h-4" />}
                    </div>

                    <div className="flex-1 max-w-[88%] space-y-3">
                      {/* Message Content Bubble */}
                      <div
                        className={`p-3.5 rounded-2xl text-xs sm:text-sm leading-relaxed ${
                          isAssistant
                            ? "bg-slate-800/80 border border-slate-700/80 text-slate-100 rounded-tl-sm shadow-sm"
                            : "bg-indigo-600 text-white rounded-tr-sm shadow-md"
                        }`}
                      >
                        {msg.content}
                      </div>

                      {/* Interactive Notification Proposal Card */}
                      {isAssistant && msg.action === "PROPOSE_NOTIFICATION" && draft && (
                        <div className="rounded-xl border border-cyan-500/40 bg-gradient-to-b from-slate-900 to-slate-950 p-4 shadow-xl text-left space-y-3">
                          <div className="flex items-center justify-between border-b border-slate-800 pb-2 flex-wrap gap-2">
                            <div className="flex items-center gap-1.5 text-xs font-bold text-cyan-400">
                              <Bell className="w-3.5 h-3.5 text-cyan-400" />
                              <span>PROPOSED PUSH NOTIFICATION</span>
                            </div>

                            {/* Target Badge */}
                            {draft.targetType === "specific" ? (
                              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-amber-500/20 text-amber-300 border border-amber-500/40">
                                <Mail className="w-3 h-3 text-amber-400" />
                                {draft.targetUserName || "Specific User"} ({draft.targetUserEmail || "1 user"})
                              </span>
                            ) : draft.targetType === "inactive" ? (
                              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-purple-500/20 text-purple-300 border border-purple-500/40">
                                <Clock className="w-3 h-3" /> Inactive Users (7d+)
                              </span>
                            ) : (
                              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-indigo-500/20 text-indigo-300 border border-indigo-500/40">
                                <Layers className="w-3 h-3" /> Target: {draft.targetType.toUpperCase()}
                              </span>
                            )}
                          </div>

                          {/* Editable Preview Card (Phone Mockup) */}
                          <div className="bg-slate-950/90 rounded-lg p-3 border border-slate-800 space-y-2">
                            <div className="flex items-center justify-between text-[11px] text-slate-400 border-b border-slate-800/80 pb-1.5">
                              <div className="flex items-center gap-1.5">
                                <div className="w-3.5 h-3.5 rounded bg-cyan-500 flex items-center justify-center text-[9px] font-bold text-slate-950">
                                  Z
                                </div>
                                <span className="font-semibold text-slate-300">Zenvora</span>
                                <span>• Notification Preview</span>
                              </div>
                              <Smartphone className="w-3.5 h-3.5 text-slate-500" />
                            </div>

                            <div>
                              <label className="text-[10px] text-slate-500 font-bold uppercase tracking-wider block">Title (English/Hinglish)</label>
                              <input
                                type="text"
                                value={draft.title}
                                onChange={(e) =>
                                  setEditingDraft((prev) => ({
                                    ...prev,
                                    [msg.id]: { ...draft, title: e.target.value },
                                  }))
                                }
                                className="w-full bg-slate-900/60 font-bold text-sm text-white focus:outline-none focus:ring-1 focus:ring-cyan-500/50 rounded px-2 py-1 mt-0.5 border border-slate-800"
                              />
                              <label className="text-[10px] text-slate-500 font-bold uppercase tracking-wider block mt-1.5">Body</label>
                              <textarea
                                rows={2}
                                value={draft.body}
                                onChange={(e) =>
                                  setEditingDraft((prev) => ({
                                    ...prev,
                                    [msg.id]: { ...draft, body: e.target.value },
                                  }))
                                }
                                className="w-full bg-slate-900/60 text-xs text-slate-200 mt-0.5 focus:outline-none focus:ring-1 focus:ring-cyan-500/50 rounded p-2 resize-none leading-relaxed border border-slate-800"
                              />
                            </div>

                            {draft.buttonText && (
                              <div className="pt-1">
                                <span className="inline-block px-3 py-1 rounded-md bg-slate-800 text-[11px] font-semibold text-cyan-400 border border-slate-700">
                                  {draft.buttonText}
                                </span>
                              </div>
                            )}
                          </div>

                          {/* Scheduling sub-panel */}
                          {isScheduling && (
                            <div className="p-3 rounded-lg bg-indigo-950/40 border border-indigo-500/30 space-y-2 animate-fade-in">
                              <div className="flex items-center justify-between text-xs text-indigo-300 font-semibold">
                                <span>Select Date & Time for Scheduled Push:</span>
                                <button
                                  onClick={() => setSchedulingMsgId(null)}
                                  className="text-slate-400 hover:text-white"
                                >
                                  <X className="w-3.5 h-3.5" />
                                </button>
                              </div>
                              <input
                                type="datetime-local"
                                value={scheduledDateTime}
                                onChange={(e) => setScheduledDateTime(e.target.value)}
                                className="w-full px-3 py-1.5 rounded bg-slate-900 border border-slate-700 text-white text-xs focus:outline-none focus:border-indigo-500"
                              />
                              <button
                                disabled={!scheduledDateTime || dStatus?.status === "sending"}
                                onClick={() => {
                                  const ts = new Date(scheduledDateTime).getTime();
                                  if (ts && ts > Date.now()) {
                                    handleConfirmAndSend(msg.id, ts);
                                  } else {
                                    alert("Please select a future date and time.");
                                  }
                                }}
                                className="w-full py-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white font-bold text-xs flex items-center justify-center gap-1.5 transition-colors"
                              >
                                <Calendar className="w-3.5 h-3.5" />
                                Confirm & Schedule Push
                              </button>
                            </div>
                          )}

                          {/* Confirmation & Action Buttons */}
                          {dStatus?.status === "success" ? (
                            <div className="p-3 rounded-lg bg-emerald-500/10 border border-emerald-500/30 flex items-center gap-2.5 text-emerald-400 text-xs">
                              <CheckCircle2 className="w-5 h-5 shrink-0" />
                              <span className="font-medium">{dStatus.message}</span>
                            </div>
                          ) : (
                            <div className="flex flex-col sm:flex-row items-center gap-2 pt-1">
                              <button
                                onClick={() => handleConfirmAndSend(msg.id)}
                                disabled={dStatus?.status === "sending"}
                                className="w-full sm:w-auto flex-1 flex items-center justify-center gap-2 px-4 py-2.5 rounded-lg bg-gradient-to-r from-emerald-600 to-teal-500 hover:from-emerald-500 hover:to-teal-400 text-white font-bold text-xs shadow-lg shadow-emerald-500/20 active:scale-95 transition-all cursor-pointer"
                              >
                                {dStatus?.status === "sending" ? (
                                  <>
                                    <RefreshCw className="w-4 h-4 animate-spin" />
                                    <span>Sending notification...</span>
                                  </>
                                ) : (
                                  <>
                                    <Check className="w-4 h-4" />
                                    <span>
                                      {draft.targetType === "specific"
                                        ? `Send to ${draft.targetUserName || draft.targetUserEmail || "User"}`
                                        : draft.targetType === "inactive"
                                        ? "Send to Inactive Users (7d+)"
                                        : "Send Now (Immediate)"}
                                    </span>
                                  </>
                                )}
                              </button>

                              <button
                                onClick={() => {
                                  setSchedulingMsgId(isScheduling ? null : msg.id);
                                  if (!scheduledDateTime) {
                                    // Default to tomorrow 10:00 AM
                                    const tomorrow = new Date();
                                    tomorrow.setDate(tomorrow.getDate() + 1);
                                    tomorrow.setHours(10, 0, 0, 0);
                                    setScheduledDateTime(tomorrow.toISOString().slice(0, 16));
                                  }
                                }}
                                className="w-full sm:w-auto px-3.5 py-2.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 text-xs font-semibold border border-slate-700 flex items-center justify-center gap-1.5 transition-colors cursor-pointer"
                              >
                                <Clock className="w-3.5 h-3.5 text-indigo-400" />
                                <span>Schedule</span>
                              </button>
                            </div>
                          )}

                          {dStatus?.status === "error" && (
                            <div className="p-2.5 rounded-lg bg-rose-500/10 border border-rose-500/30 text-rose-400 text-xs flex items-center gap-2">
                              <AlertCircle className="w-4 h-4 shrink-0" />
                              <span>{dStatus.message}</span>
                            </div>
                          )}
                        </div>
                      )}

                      {/* Interactive Analytics Digest Card */}
                      {isAssistant && msg.action === "ANALYTICS_DIGEST" && msg.analyticsSummary && (
                        <div className="rounded-xl border border-indigo-500/30 bg-gradient-to-b from-slate-900 to-slate-950 p-4 shadow-xl text-left space-y-3">
                          <div className="flex items-center gap-2 border-b border-slate-800 pb-2">
                            <BarChart3 className="w-4 h-4 text-indigo-400" />
                            <span className="text-xs font-bold text-indigo-300 uppercase tracking-wider">
                              {msg.analyticsSummary.headline || "Executive Daily Intelligence Digest"}
                            </span>
                          </div>

                          <div className="grid grid-cols-2 gap-2">
                            {msg.analyticsSummary.kpis?.map((kpi, kIdx) => (
                              <div key={kIdx} className="bg-slate-950/80 p-2.5 rounded-lg border border-slate-800">
                                <div className="text-[11px] text-slate-400">{kpi.label}</div>
                                <div
                                  className={`text-base font-extrabold mt-0.5 ${
                                    kpi.status === "positive"
                                      ? "text-emerald-400"
                                      : kpi.status === "warning"
                                      ? "text-amber-400"
                                      : "text-white"
                                  }`}
                                >
                                  {kpi.value}
                                </div>
                              </div>
                            ))}
                          </div>

                          {msg.analyticsSummary.highlights && (
                            <div className="space-y-1.5 pt-1">
                              <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400">Key Highlights</div>
                              {msg.analyticsSummary.highlights.map((h, hIdx) => (
                                <div key={hIdx} className="text-xs text-slate-300 flex items-start gap-1.5">
                                  <span className="text-cyan-400 font-bold">•</span>
                                  <span>{h}</span>
                                </div>
                              ))}
                            </div>
                          )}
                        </div>
                      )}
                    </div>
                  </div>
                );
              })}
              <div ref={messagesEndRef} />
            </div>

            {/* Input Bar */}
            <div className="p-4 border-t border-slate-800 bg-slate-950/70 space-y-2">
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  handleSendMessage();
                }}
                className="flex items-center gap-2"
              >
                <input
                  type="text"
                  value={input}
                  onChange={(e) => setInput(e.target.value)}
                  placeholder="Ask anything or e.g.: 'Message john@gmail.com about document security'..."
                  disabled={isSending}
                  className="flex-1 bg-slate-900 border border-slate-800 rounded-xl px-4 py-2.5 text-xs sm:text-sm text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-cyan-500/50 transition-all"
                />
                <button
                  type="submit"
                  disabled={!input.trim() || isSending}
                  className="p-2.5 rounded-xl bg-gradient-to-r from-violet-600 to-indigo-600 hover:from-violet-500 hover:to-indigo-500 disabled:opacity-40 text-white shadow-lg shadow-indigo-500/20 active:scale-95 transition-all cursor-pointer"
                >
                  {isSending ? <RefreshCw className="w-4 h-4 animate-spin" /> : <Send className="w-4 h-4" />}
                </button>
              </form>
              <div className="flex items-center justify-between text-[11px] text-slate-500 px-1">
                <span>English & Hinglish notifications · Full Telemetry Aware</span>
                <span>Press Enter to send</span>
              </div>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
