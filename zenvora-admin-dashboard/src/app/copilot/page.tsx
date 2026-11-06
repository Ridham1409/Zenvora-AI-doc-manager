"use client";

import React, { useState, useEffect, useRef } from "react";
import { DashboardLayout } from "../../components/layout/DashboardLayout";
import {
  Sparkles,
  Send,
  Bot,
  User,
  Check,
  Bell,
  Clock,
  RefreshCw,
  BarChart3,
  CheckCircle2,
  AlertCircle,
  Smartphone,
  ChevronRight,
  Shield,
  Layers,
  ArrowRight,
  Calendar,
} from "lucide-react";
import {
  getCachedUsers,
  UserTelemetryItem,
} from "../../lib/services/user-telemetry-store";

interface NotificationDraft {
  title: string;
  body: string;
  targetType: string;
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

const QUICK_PROMPTS = [
  { label: "🪔 આજના તહેવારનો મેસેજ બનાવો (Dhanteras / Diwali Greeting)", text: "આજના તહેવાર માટે (ધનતેરસ/દિવાળી/નવું વર્ષ) બધા યુઝર્સ માટે એક આકર્ષક અને યુનિક પુશ નોટિફિકેશન મેસેજ બનાવો જે દસ્તાવેજ સુરક્ષા સાથે જોડાયેલ હોય." },
  { label: "📊 આજનો દૈનિક એનાલિટિક્સ રિપોર્ટ આપો", text: "આજના દિવસનો પૂર્ણ એનાલિટિક્સ રિપોર્ટ આપો: કેટલા યુઝર્સ એક્ટિવ છે, નવા કેટલા આવ્યા, અને એપની સ્થિતિ કેવી છે?" },
  { label: "💤 ૭ દિવસથી ઇનએક્ટિવ યુઝર્સને રી-એન્ગેજ કરો", text: "જે યુઝર્સે છેલ્લા 7 દિવસથી એપ નથી ખોલી, તેમના માટે 'Your document is safe' વાળો રિટેન્શન નોટિફિકેશન મેસેજ તૈયાર કરો." },
  { label: "📄 Default PDF Quest માટે પુશ મેસેજ", text: "જે યુઝર્સે Zenvora ને Default PDF નથી બનાવ્યું, તેમના માટે 2 ફ્રી ક્રેડિટ્સ ઓફર કરતી નોટિફિકેશન ડ્રાફ્ટ કરો." },
  { label: "📈 યુઝર ગ્રોથ અને ડ્રોપ-ઓફ એનાલિસિસ", text: "ક્વેસ્ટ સ્ટેપ્સ અને યુઝર ડ્રોપ-ઓફનું ઊંડાણપૂર્વક એનાલિસિસ કરીને મને ગ્રોથ વધારવાની વ્યૂહરચના આપો." },
];

export default function CopilotPage() {
  const [input, setInput] = useState("");
  const [isSending, setIsSending] = useState(false);
  const [messages, setMessages] = useState<ChatMessage[]>(() => [
    {
      id: "welcome-full-1",
      role: "assistant",
      content:
        "નમસ્તે! હું ઝેનવોરા એડમિન AI Copilot કમાન્ડ સેન્ટર છું. હું સમગ્ર સિસ્ટમનું રિયલ-ટાઇમ એનાલિસિસ કરું છું અને તમારા કહ્યા પ્રમાણે ભારતીય કેલેન્ડર મુજબ તહેવારોના મેસેજ ડ્રાફ્ટ કરીને કન્ફર્મેશન બાદ બધા યુઝર્સને પુશ કરી શકું છું.",
      timestamp: Date.now(),
    },
  ]);

  const [dispatchStatus, setDispatchStatus] = useState<{
    [messageId: string]: { status: "idle" | "sending" | "success" | "error"; message?: string; count?: number };
  }>({});

  const [editingDraft, setEditingDraft] = useState<{ [messageId: string]: NotificationDraft }>({});
  const messagesEndRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages]);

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

      const response = await fetch("/api/ai/copilot", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          prompt: textToSend,
          history: updatedMessages.map((m) => ({ role: m.role, content: m.content })),
          telemetryContext,
        }),
      });

      const resData = await response.json();
      if (!response.ok || !resData.success) {
        throw new Error(resData.error || "Failed to get AI copilot response");
      }

      const aiData = resData.data;
      const assistantMsgId = `assistant-${Date.now()}`;

      const assistantMsg: ChatMessage = {
        id: assistantMsgId,
        role: "assistant",
        content: aiData.reply || "Done.",
        action: aiData.action,
        notification: aiData.notification,
        analyticsSummary: aiData.analyticsSummary,
        timestamp: Date.now(),
      };

      setMessages((prev) => [...prev, assistantMsg]);

      if (aiData.notification) {
        setEditingDraft((prev) => ({
          ...prev,
          [assistantMsgId]: { ...aiData.notification },
        }));
      }
    } catch (err: any) {
      const errorMsg: ChatMessage = {
        id: `err-${Date.now()}`,
        role: "assistant",
        content: `ક્ષમા કરશો, એરર આવી: ${err.message || "કનેક્શન નિષ્ફળ"}.`,
        timestamp: Date.now(),
      };
      setMessages((prev) => [...prev, errorMsg]);
    } finally {
      setIsSending(false);
    }
  };

  const handleConfirmAndSend = async (messageId: string) => {
    const draft = editingDraft[messageId];
    if (!draft) return;

    setDispatchStatus((prev) => ({
      ...prev,
      [messageId]: { status: "sending" },
    }));

    try {
      const response = await fetch("/api/notifications/send", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          targetType: draft.targetType || "all",
          title: draft.title,
          body: draft.body,
          buttonText: draft.buttonText || "Open Zenvora",
          targetUrl: draft.targetUrl || "zenvora://home",
          useUserNameTemplate: true,
          actionType: "general",
        }),
      });

      const data = await response.json();
      if (!response.ok || !data.success) {
        throw new Error(data.error || "Failed to send notification");
      }

      setDispatchStatus((prev) => ({
        ...prev,
        [messageId]: {
          status: "success",
          count: data.sentCount || data.recipientCount || 0,
          message: `સફળતાપૂર્વક ${data.sentCount || 0} એક્ટિવ ડિવાઇસ પર મોકલાઈ ગયું!`,
        },
      }));
    } catch (err: any) {
      setDispatchStatus((prev) => ({
        ...prev,
        [messageId]: {
          status: "error",
          message: err.message || "Failed to send notification",
        },
      }));
    }
  };

  return (
    <DashboardLayout>
      <div className="max-w-5xl mx-auto space-y-6">
        {/* Header */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 p-6 rounded-2xl bg-gradient-to-r from-slate-900 via-slate-900/90 to-slate-950 border border-slate-800 shadow-xl">
          <div className="flex items-center gap-4">
            <div className="w-12 h-12 rounded-2xl bg-gradient-to-tr from-zenvora-600 to-zenvora-cyan flex items-center justify-center text-white shadow-lg shadow-cyan-500/25">
              <Sparkles className="w-6 h-6 text-amber-200" />
            </div>
            <div>
              <div className="flex items-center gap-2.5">
                <h1 className="text-xl font-bold text-white tracking-tight">Zen AI Copilot Command Center</h1>
                <span className="text-[10px] px-2.5 py-0.5 rounded-full bg-cyan-500/10 text-cyan-400 border border-cyan-500/30 font-mono">
                  Gemini 2.0 Flash
                </span>
              </div>
              <p className="text-xs text-slate-400 mt-1">
                ભારતીય તહેવારોનું બુદ્ધિશાળી શેડ્યુલિંગ, વન-ક્લિક પુશ નોટિફિકેશન અને દૈનિક એનાલિટિક્સ એન્જિન
              </p>
            </div>
          </div>
        </div>

        {/* Quick Action Chips */}
        <div className="flex items-center gap-2 overflow-x-auto pb-2 scrollbar-none">
          {QUICK_PROMPTS.map((qp, idx) => (
            <button
              key={idx}
              onClick={() => handleSendMessage(qp.text)}
              disabled={isSending}
              className="shrink-0 px-3.5 py-2 rounded-xl bg-slate-900 hover:bg-slate-800 text-slate-300 hover:text-white text-xs font-medium border border-slate-800 hover:border-cyan-500/40 transition-all shadow-sm"
            >
              <span>{qp.label}</span>
            </button>
          ))}
        </div>

        {/* Chat Stream Window */}
        <div className="rounded-2xl border border-slate-800 bg-slate-950/70 p-6 shadow-2xl min-h-[500px] flex flex-col justify-between">
          <div className="space-y-5 flex-1 overflow-y-auto max-h-[600px] pr-2">
            {messages.map((msg) => {
              const isAssistant = msg.role === "assistant";
              const draft = editingDraft[msg.id];
              const dStatus = dispatchStatus[msg.id];

              return (
                <div key={msg.id} className={`flex gap-3.5 ${isAssistant ? "justify-start" : "justify-end"}`}>
                  {isAssistant && (
                    <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-cyan-600 to-indigo-600 flex items-center justify-center text-white shrink-0 mt-0.5 shadow-md shadow-cyan-500/20">
                      <Bot className="w-4 h-4" />
                    </div>
                  )}

                  <div className={`max-w-[85%] space-y-3.5 ${isAssistant ? "" : "text-right"}`}>
                    <div
                      className={`inline-block p-4 rounded-2xl text-sm leading-relaxed ${
                        isAssistant
                          ? "bg-slate-900/90 border border-slate-800 text-slate-200 text-left shadow-lg"
                          : "bg-gradient-to-r from-zenvora-600 to-zenvora-cyan text-white shadow-lg text-left"
                      }`}
                    >
                      <p className="whitespace-pre-wrap">{msg.content}</p>
                    </div>

                    {/* Interactive Notification Card */}
                    {isAssistant && msg.action === "PROPOSE_NOTIFICATION" && draft && (
                      <div className="rounded-2xl border border-cyan-500/40 bg-gradient-to-b from-slate-900 via-slate-950 to-slate-900 p-5 shadow-2xl text-left space-y-4">
                        <div className="flex items-center justify-between border-b border-slate-800/80 pb-3">
                          <div className="flex items-center gap-2">
                            <Bell className="w-4 h-4 text-cyan-400" />
                            <span className="text-xs font-bold uppercase tracking-wider text-cyan-300">
                              Notification Proposal Ready For Review
                            </span>
                          </div>
                          <span className="text-xs px-2.5 py-0.5 rounded-full bg-cyan-500/20 text-cyan-300 font-mono">
                            🎯 Target: {draft.targetType || "All Users"}
                          </span>
                        </div>

                        {/* Android Mock Preview */}
                        <div className="p-4 rounded-xl bg-slate-900/90 border border-slate-800 shadow-inner space-y-2.5">
                          <div className="flex items-center justify-between text-xs text-slate-400">
                            <div className="flex items-center gap-2">
                              <div className="w-4 h-4 rounded bg-zenvora-cyan flex items-center justify-center text-[10px] font-bold text-slate-950">
                                Z
                              </div>
                              <span className="font-semibold text-slate-200">Zenvora</span>
                              <span>• Just now</span>
                            </div>
                            <Smartphone className="w-4 h-4 text-slate-500" />
                          </div>

                          <div className="space-y-1">
                            <input
                              type="text"
                              value={draft.title}
                              onChange={(e) =>
                                setEditingDraft((prev) => ({
                                  ...prev,
                                  [msg.id]: { ...draft, title: e.target.value },
                                }))
                              }
                              className="w-full bg-transparent font-bold text-sm text-white focus:outline-none focus:ring-1 focus:ring-cyan-500/50 rounded px-1"
                            />
                            <textarea
                              rows={2}
                              value={draft.body}
                              onChange={(e) =>
                                setEditingDraft((prev) => ({
                                  ...prev,
                                  [msg.id]: { ...draft, body: e.target.value },
                                }))
                              }
                              className="w-full bg-transparent text-xs text-slate-300 focus:outline-none focus:ring-1 focus:ring-cyan-500/50 rounded p-1 resize-none leading-relaxed"
                            />
                          </div>

                          {draft.buttonText && (
                            <div className="pt-1">
                              <span className="inline-block px-3 py-1 rounded-md bg-slate-800 text-xs font-semibold text-cyan-400 border border-slate-700">
                                {draft.buttonText}
                              </span>
                            </div>
                          )}
                        </div>

                        {/* Action buttons */}
                        {dStatus?.status === "success" ? (
                          <div className="p-3.5 rounded-xl bg-emerald-500/10 border border-emerald-500/30 flex items-center gap-3 text-emerald-400 text-xs">
                            <CheckCircle2 className="w-5 h-5 shrink-0" />
                            <span className="font-semibold">{dStatus.message}</span>
                          </div>
                        ) : (
                          <div className="flex flex-col sm:flex-row items-center gap-3 pt-1">
                            <button
                              onClick={() => handleConfirmAndSend(msg.id)}
                              disabled={dStatus?.status === "sending"}
                              className="w-full sm:w-auto flex-1 flex items-center justify-center gap-2 px-5 py-3 rounded-xl bg-gradient-to-r from-emerald-600 to-teal-500 hover:from-emerald-500 hover:to-teal-400 text-white font-bold text-xs shadow-lg shadow-emerald-500/25 active:scale-95 transition-all"
                            >
                              {dStatus?.status === "sending" ? (
                                <>
                                  <RefreshCw className="w-4 h-4 animate-spin" />
                                  <span>બધા યુઝર્સને મોકલાઈ રહ્યું છે...</span>
                                </>
                              ) : (
                                <>
                                  <Check className="w-4 h-4" />
                                  <span>✅ હા, બધા યુઝર્સને મોકલી દો (Send to All Users)</span>
                                </>
                              )}
                            </button>

                            <button
                              onClick={() => {
                                alert(`શેડ્યૂલ વિકલ્પ: ${draft.suggestedTime || "આજે સવારે 09:00 AM"}`);
                              }}
                              className="w-full sm:w-auto px-4 py-3 rounded-xl bg-slate-800 hover:bg-slate-750 text-slate-300 text-xs font-medium border border-slate-700 flex items-center justify-center gap-2 transition-colors"
                            >
                              <Clock className="w-4 h-4" />
                              <span>Schedule Time</span>
                            </button>
                          </div>
                        )}

                        {dStatus?.status === "error" && (
                          <div className="p-3 rounded-xl bg-rose-500/10 border border-rose-500/30 text-rose-400 text-xs flex items-center gap-2">
                            <AlertCircle className="w-4 h-4 shrink-0" />
                            <span>{dStatus.message}</span>
                          </div>
                        )}
                      </div>
                    )}

                    {/* Analytics Digest Card */}
                    {isAssistant && msg.action === "ANALYTICS_DIGEST" && msg.analyticsSummary && (
                      <div className="rounded-2xl border border-indigo-500/30 bg-gradient-to-b from-slate-900 via-slate-950 to-slate-900 p-5 shadow-2xl text-left space-y-4">
                        <div className="flex items-center gap-2 border-b border-slate-800 pb-3">
                          <BarChart3 className="w-4 h-4 text-indigo-400" />
                          <span className="text-xs font-bold text-indigo-300 uppercase tracking-wider">
                            {msg.analyticsSummary.headline || "Executive Daily Intelligence Digest"}
                          </span>
                        </div>

                        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
                          {msg.analyticsSummary.kpis?.map((kpi, kIdx) => (
                            <div key={kIdx} className="p-3 rounded-xl bg-slate-900/90 border border-slate-800">
                              <span className="text-[11px] text-slate-400 block">{kpi.label}</span>
                              <span className="text-lg font-bold text-white block mt-1 font-mono">
                                {kpi.value}
                              </span>
                            </div>
                          ))}
                        </div>

                        {msg.analyticsSummary.highlights && (
                          <div className="space-y-1.5 pt-1">
                            <span className="text-xs font-bold text-slate-300 uppercase tracking-wider">
                              Key Highlights:
                            </span>
                            <ul className="space-y-1.5 text-xs text-slate-300 pl-4 list-disc leading-relaxed">
                              {msg.analyticsSummary.highlights.map((hl, hIdx) => (
                                <li key={hIdx}>{hl}</li>
                              ))}
                            </ul>
                          </div>
                        )}

                        {msg.analyticsSummary.actionableRecommendations && (
                          <div className="pt-3 border-t border-slate-800/80">
                            <span className="text-xs font-bold text-amber-400 uppercase tracking-wider block mb-2">
                              💡 Recommended Next Actions:
                            </span>
                            <div className="space-y-2">
                              {msg.analyticsSummary.actionableRecommendations.map((act, aIdx) => (
                                <button
                                  key={aIdx}
                                  onClick={() => handleSendMessage(act)}
                                  className="w-full text-left p-3 rounded-xl bg-slate-900 hover:bg-slate-850 text-xs text-slate-300 hover:text-white border border-slate-800 hover:border-indigo-500/50 flex items-center justify-between transition-colors group"
                                >
                                  <span>{act}</span>
                                  <ChevronRight className="w-4 h-4 text-slate-500 group-hover:text-indigo-400" />
                                </button>
                              ))}
                            </div>
                          </div>
                        )}
                      </div>
                    )}
                  </div>

                  {!isAssistant && (
                    <div className="w-9 h-9 rounded-xl bg-slate-800 border border-slate-700 flex items-center justify-center text-slate-300 shrink-0 mt-0.5">
                      <User className="w-4 h-4" />
                    </div>
                  )}
                </div>
              );
            })}

            {isSending && (
              <div className="flex gap-3.5 items-center">
                <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-cyan-600 to-indigo-600 flex items-center justify-center text-white shrink-0">
                  <Bot className="w-4 h-4 animate-spin" />
                </div>
                <div className="p-4 rounded-2xl bg-slate-900 border border-slate-800 text-xs text-slate-400 flex items-center gap-2.5">
                  <Sparkles className="w-4 h-4 text-cyan-400 animate-pulse" />
                  <span>ઝેનવોરા AI વિચારણા અને ડેટા એનાલિસિસ કરી રહ્યું છે...</span>
                </div>
              </div>
            )}
            <div ref={messagesEndRef} />
          </div>

          {/* Input Bar */}
          <div className="pt-4 border-t border-slate-800 mt-4">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                handleSendMessage();
              }}
              className="flex items-center gap-3"
            >
              <input
                type="text"
                value={input}
                onChange={(e) => setInput(e.target.value)}
                placeholder="લખો: 'ધનતેરસ નો મેસેજ બનાવીને બધાને મોકલી દે' અથવા 'આજનો એનાલિટિક્સ રિપોર્ટ આપ'..."
                disabled={isSending}
                className="flex-1 bg-slate-900 border border-slate-800 rounded-xl px-5 py-3.5 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500/60 focus:ring-1 focus:ring-cyan-500/60 transition-all shadow-inner"
              />
              <button
                type="submit"
                disabled={!input.trim() || isSending}
                className="px-6 py-3.5 rounded-xl bg-gradient-to-r from-zenvora-600 to-zenvora-cyan text-white text-xs font-bold disabled:opacity-50 disabled:cursor-not-allowed hover:opacity-90 active:scale-95 transition-all shadow-lg shadow-cyan-500/20 flex items-center gap-2"
              >
                <Send className="w-4 h-4" />
                <span>મોકલો</span>
              </button>
            </form>
          </div>
        </div>
      </div>
    </DashboardLayout>
  );
}
