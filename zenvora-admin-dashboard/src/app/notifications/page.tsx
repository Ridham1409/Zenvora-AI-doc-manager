"use client";

import React, { useState, useEffect, useMemo } from "react";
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
  Filter,
  FileText,
  BellOff,
  Phone,
  Check,
  ExternalLink,
  Link2,
} from "lucide-react";
import { Button } from "@/components/ui/Button";

interface UserOption {
  id: string;
  displayName: string;
  email?: string;
  phoneNumber?: string;
  hasFcmToken: boolean;
  isDefaultPdfViewer?: boolean;
  hasNotificationPermission?: boolean;
  lastActiveAt?: number;
}

export default function NotificationsPage() {
  const [targetType, setTargetType] = useState<
    "all" | "inactive" | "not_default_pdf" | "no_permission" | "specific"
  >("all");
  const [title, setTitle] = useState("Your documents are safe with Zenvora 🛡️");
  const [body, setBody] = useState("Hey {{name}}, don't forget to organize your latest receipts and documents today!");
  const [buttonText, setButtonText] = useState("");
  const [targetUrl, setTargetUrl] = useState("");
  const [actionType, setActionType] = useState<"general" | "reminder" | "security" | "update">("reminder");
  const [useUserNameTemplate, setUseUserNameTemplate] = useState(true);

  const [users, setUsers] = useState<UserOption[]>([]);
  const [selectedUserIds, setSelectedUserIds] = useState<string[]>([]);
  const [searchUserQuery, setSearchUserQuery] = useState("");
  const [userListFilter, setUserListFilter] = useState<"all" | "not_default_pdf" | "no_permission" | "has_token">("all");
  const [isLoadingUsers, setIsLoadingUsers] = useState(false);
  const [isSending, setIsSending] = useState(false);
  const [resultMessage, setResultMessage] = useState<{ type: "success" | "error"; text: string } | null>(null);

  // Load user directory to allow granular user targeting
  useEffect(() => {
    async function fetchUsers() {
      setIsLoadingUsers(true);
      try {
        const res = await fetch("/api/users");
        if (res.ok) {
          const data = await res.json();
          const rawUsers = data.data?.users || data.users || [];
          const items: UserOption[] = rawUsers.map((u: any) => ({
            id: u.uid || u.id,
            displayName: u.customDisplayName || u.displayName || u.name || u.email?.split("@")[0] || "User " + (u.uid || u.id).slice(0, 5),
            email: u.email,
            phoneNumber: u.phoneNumber || "",
            hasFcmToken: Boolean(u.fcmToken),
            isDefaultPdfViewer: Boolean(u.isDefaultPdfViewer),
            hasNotificationPermission: Boolean(u.hasNotificationPermission !== undefined ? u.hasNotificationPermission : Boolean(u.fcmToken)),
            lastActiveAt: u.lastActiveAt,
          }));
          setUsers(items);
        }
      } catch (err) {
        console.error("Failed to load users for notifications:", err);
      } finally {
        setIsLoadingUsers(false);
      }
    }
    fetchUsers();
    // Parse URL params for pre-selected users or targets
    if (typeof window !== "undefined") {
      const params = new URLSearchParams(window.location.search);
      const target = params.get("target");
      const selected = params.get("selected")?.split(",").filter(Boolean);
      if (selected && selected.length > 0) {
        setTargetType("specific");
        setSelectedUserIds(selected);
      } else if (target && ["all", "inactive", "not_default_pdf", "no_permission", "specific"].includes(target)) {
        setTargetType(target as any);
      }
    }
  }, []);

  const notDefaultPdfUsers = useMemo(() => users.filter((u) => !u.isDefaultPdfViewer), [users]);
  const noPermissionUsers = useMemo(() => users.filter((u) => !u.hasNotificationPermission), [users]);
  const inactiveUsers = useMemo(() => {
    const now = Date.now();
    const sevenDaysMs = 7 * 24 * 60 * 60 * 1000;
    return users.filter((u) => u.lastActiveAt && now - u.lastActiveAt >= sevenDaysMs);
  }, [users]);

  const applyPresetTemplate = (type: "default_pdf" | "permission" | "security" | "ai_feature") => {
    if (type === "default_pdf") {
      setTitle("⚡ Set Zenvora as Default PDF Viewer");
      setBody("Hey {{name}}, make Zenvora your default PDF viewer to open documents instantly with AI summary and search!");
      setButtonText("⚡ Set as Default");
      setTargetUrl("zenvora://settings/default_pdf");
      setActionType("update");
    } else if (type === "permission") {
      setTitle("🔔 Stay updated with Zenvora");
      setBody("Hey {{name}}, enable notifications so you never miss important document updates and security alerts!");
      setButtonText("🔔 Enable Now");
      setTargetUrl("zenvora://settings/notifications");
      setActionType("reminder");
    } else if (type === "ai_feature") {
      setTitle("🤖 Read & Chat with Your PDFs using AI");
      setBody("Hey {{name}}, you can now ask questions, summarize pages, and translate any PDF directly with Zen AI!");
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

  const handleSend = async () => {
    if (!title.trim() || !body.trim()) {
      setResultMessage({ type: "error", text: "Please enter both Title and Message." });
      return;
    }

    if (targetType === "specific" && selectedUserIds.length === 0) {
      setResultMessage({ type: "error", text: "Please select at least one specific user to send to." });
      return;
    }

    setIsSending(true);
    setResultMessage(null);

    try {
      const res = await fetch("/api/notifications/send", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          targetType,
          targetUserIds: selectedUserIds,
          title,
          body,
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
          text: data.message || `Successfully sent to ${data.sentCount || 0} user(s)!`,
        });
      } else {
        setResultMessage({
          type: "error",
          text: data.error || "Failed to dispatch notifications.",
        });
      }
    } catch (err: any) {
      setResultMessage({
        type: "error",
        text: err.message || "Network error while sending notifications.",
      });
    } finally {
      setIsSending(false);
    }
  };

  const filteredUsers = useMemo(() => {
    let result = users;

    if (userListFilter === "not_default_pdf") {
      result = result.filter((u) => !u.isDefaultPdfViewer);
    } else if (userListFilter === "no_permission") {
      result = result.filter((u) => !u.hasNotificationPermission);
    } else if (userListFilter === "has_token") {
      result = result.filter((u) => u.hasFcmToken);
    }

    if (searchUserQuery.trim()) {
      const q = searchUserQuery.toLowerCase().trim();
      result = result.filter(
        (u) =>
          u.displayName.toLowerCase().includes(q) ||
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
    const filteredIds = filteredUsers.map((u) => u.id);
    const allSelected = filteredIds.every((id) => selectedUserIds.includes(id));
    if (allSelected) {
      setSelectedUserIds((prev) => prev.filter((id) => !filteredIds.includes(id)));
    } else {
      setSelectedUserIds((prev) => Array.from(new Set([...prev, ...filteredIds])));
    }
  };

  return (
    <div className="space-y-6 max-w-5xl">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-white flex items-center gap-2.5">
            <Bell className="w-7 h-7 text-cyan-400" />
            Push Notification Command Center
          </h1>
          <p className="text-sm text-slate-400 mt-1">
            Dispatch personalized, WhatsApp-style heads-up status bar notifications with action buttons and custom links directly to users' phones.
          </p>
        </div>
      </div>

      {resultMessage && (
        <div
          className={`p-4 rounded-xl flex items-start gap-3 border ${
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
          <span className="text-sm">{resultMessage.text}</span>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Form Controls */}
        <div className="lg:col-span-2 space-y-6">
          {/* Target Audience Selector */}
          <div className="bg-slate-900/60 border border-slate-800 rounded-2xl p-5 backdrop-blur-sm space-y-4">
            <label className="text-xs font-semibold text-slate-400 uppercase tracking-wider block">
              1. Choose Target Audience Segment
            </label>
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3">
              <button
                type="button"
                onClick={() => setTargetType("all")}
                className={`p-3.5 rounded-xl border text-left transition-all ${
                  targetType === "all"
                    ? "bg-blue-600/20 border-blue-500 text-white shadow-lg shadow-blue-500/10"
                    : "bg-slate-800/40 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                }`}
              >
                <Users className="w-4 h-4 mb-1.5 text-blue-400" />
                <div className="font-semibold text-xs text-white">All Users ({users.length})</div>
                <div className="text-[11px] text-slate-400 mt-0.5">Broadcast to entire user base</div>
              </button>

              <button
                type="button"
                onClick={() => setTargetType("inactive")}
                className={`p-3.5 rounded-xl border text-left transition-all ${
                  targetType === "inactive"
                    ? "bg-amber-600/20 border-amber-500 text-white shadow-lg shadow-amber-500/10"
                    : "bg-slate-800/40 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                }`}
              >
                <Clock className="w-4 h-4 mb-1.5 text-amber-400" />
                <div className="font-semibold text-xs text-white">Inactive 7+ Days ({inactiveUsers.length})</div>
                <div className="text-[11px] text-slate-400 mt-0.5">Re-engage slipping users</div>
              </button>

              <button
                type="button"
                onClick={() => setTargetType("not_default_pdf")}
                className={`p-3.5 rounded-xl border text-left transition-all ${
                  targetType === "not_default_pdf"
                    ? "bg-purple-600/20 border-purple-500 text-white shadow-lg shadow-purple-500/10"
                    : "bg-slate-800/40 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                }`}
              >
                <FileText className="w-4 h-4 mb-1.5 text-purple-400" />
                <div className="font-semibold text-xs text-white">Not Default PDF ({notDefaultPdfUsers.length})</div>
                <div className="text-[11px] text-slate-400 mt-0.5">Prompt to set as default reader</div>
              </button>

              <button
                type="button"
                onClick={() => setTargetType("no_permission")}
                className={`p-3.5 rounded-xl border text-left transition-all ${
                  targetType === "no_permission"
                    ? "bg-rose-600/20 border-rose-500 text-white shadow-lg shadow-rose-500/10"
                    : "bg-slate-800/40 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                }`}
              >
                <BellOff className="w-4 h-4 mb-1.5 text-rose-400" />
                <div className="font-semibold text-xs text-white">No Permission ({noPermissionUsers.length})</div>
                <div className="text-[11px] text-slate-400 mt-0.5">Users who turned off alerts</div>
              </button>

              <button
                type="button"
                onClick={() => setTargetType("specific")}
                className={`p-3.5 rounded-xl border text-left transition-all sm:col-span-2 ${
                  targetType === "specific"
                    ? "bg-cyan-600/20 border-cyan-500 text-white shadow-lg shadow-cyan-500/10"
                    : "bg-slate-800/40 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                }`}
              >
                <UserCheck className="w-4 h-4 mb-1.5 text-cyan-400" />
                <div className="font-semibold text-xs text-white">Pick Specific Users ({selectedUserIds.length} selected)</div>
                <div className="text-[11px] text-slate-400 mt-0.5">Filter & select custom user accounts</div>
              </button>
            </div>

            {/* Granular User Picker if 'specific' is selected */}
            {targetType === "specific" && (
              <div className="mt-4 pt-4 border-t border-slate-800 space-y-3">
                {/* Filter and Bulk Action Row */}
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-1.5 text-[11px]">
                    <span className="text-slate-400 mr-1">Filter list:</span>
                    <button
                      type="button"
                      onClick={() => setUserListFilter("all")}
                      className={`px-2 py-0.5 rounded-md border ${
                        userListFilter === "all"
                          ? "bg-slate-800 border-cyan-500 text-cyan-300 font-semibold"
                          : "bg-slate-900 border-slate-800 text-slate-400 hover:text-slate-200"
                      }`}
                    >
                      All ({users.length})
                    </button>
                    <button
                      type="button"
                      onClick={() => setUserListFilter("not_default_pdf")}
                      className={`px-2 py-0.5 rounded-md border ${
                        userListFilter === "not_default_pdf"
                          ? "bg-amber-950/60 border-amber-500 text-amber-300 font-semibold"
                          : "bg-slate-900 border-slate-800 text-slate-400 hover:text-slate-200"
                      }`}
                    >
                      ❌ Not Default ({notDefaultPdfUsers.length})
                    </button>
                    <button
                      type="button"
                      onClick={() => setUserListFilter("no_permission")}
                      className={`px-2 py-0.5 rounded-md border ${
                        userListFilter === "no_permission"
                          ? "bg-rose-950/60 border-rose-500 text-rose-300 font-semibold"
                          : "bg-slate-900 border-slate-800 text-slate-400 hover:text-slate-200"
                      }`}
                    >
                      ⚠️ Blocked ({noPermissionUsers.length})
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
                    placeholder="Search by name, phone or email..."
                    className="w-full bg-slate-950 border border-slate-800 rounded-lg pl-9 pr-3 py-1.5 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <div className="max-h-48 overflow-y-auto space-y-1.5 pr-1 border border-slate-800/80 rounded-xl p-2 bg-slate-950/40">
                  {isLoadingUsers ? (
                    <div className="text-center py-4 text-xs text-slate-500">Loading user directory...</div>
                  ) : filteredUsers.length === 0 ? (
                    <div className="text-center py-4 text-xs text-slate-500">No matching users found.</div>
                  ) : (
                    filteredUsers.map((u) => {
                      const isSelected = selectedUserIds.includes(u.id);
                      return (
                        <div
                          key={u.id}
                          onClick={() => toggleUserSelection(u.id)}
                          className={`flex items-center justify-between p-2 rounded-lg cursor-pointer transition-all border text-xs ${
                            isSelected
                              ? "bg-cyan-950/30 border-cyan-600/50 text-white"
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
                            <span className="font-medium truncate">{u.displayName}</span>
                            {u.phoneNumber && (
                              <span className="text-[11px] text-slate-400 shrink-0 font-mono">({u.phoneNumber})</span>
                            )}
                          </div>

                          <div className="flex items-center gap-1.5 shrink-0 text-[10px]">
                            {u.isDefaultPdfViewer ? (
                              <span className="px-1.5 py-0.5 rounded text-[10px] bg-emerald-950/60 text-emerald-400 border border-emerald-800/50">
                                ✓ Default
                              </span>
                            ) : (
                              <span className="px-1.5 py-0.5 rounded text-[10px] bg-amber-950/60 text-amber-400 border border-amber-800/50">
                                ✕ Not Default
                              </span>
                            )}
                            {u.hasFcmToken ? (
                              <span className="px-1.5 py-0.5 rounded text-[10px] bg-emerald-950/60 text-emerald-400 border border-emerald-800/50">
                                🔔 Push Ready
                              </span>
                            ) : (
                              <span className="px-1.5 py-0.5 rounded text-[10px] bg-slate-800 text-slate-500">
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

          {/* Message Content Form */}
          <div className="bg-slate-900/60 border border-slate-800 rounded-2xl p-5 backdrop-blur-sm space-y-4">
            <div className="flex items-center justify-between">
              <label className="text-xs font-semibold text-slate-400 uppercase tracking-wider block">
                2. Message Content & Personalization
              </label>
              <label className="flex items-center gap-2 cursor-pointer text-xs text-cyan-400">
                <input
                  type="checkbox"
                  checked={useUserNameTemplate}
                  onChange={(e) => setUseUserNameTemplate(e.target.checked)}
                  className="rounded border-slate-700 text-cyan-500 focus:ring-0 cursor-pointer"
                />
                Auto-replace <code className="bg-slate-800 px-1.5 py-0.5 rounded text-[11px] font-mono text-cyan-300">&#123;&#123;name&#125;&#125;</code> with User's Name
              </label>
            </div>

            {/* Quick Template Presets */}
            <div className="flex flex-wrap items-center gap-2 text-xs">
              <span className="text-slate-400 text-[11px]">Quick Presets:</span>
              <button
                type="button"
                onClick={() => applyPresetTemplate("ai_feature")}
                className="px-2.5 py-1 rounded-lg bg-slate-800 hover:bg-slate-700 text-cyan-300 border border-cyan-500/30 text-[11px] flex items-center gap-1"
              >
                <Sparkles className="w-3 h-3 text-cyan-400" />
                🤖 Zen AI Chat
              </button>
              <button
                type="button"
                onClick={() => applyPresetTemplate("default_pdf")}
                className="px-2.5 py-1 rounded-lg bg-slate-800 hover:bg-slate-700 text-amber-300 border border-amber-500/30 text-[11px]"
              >
                ⚡ Default PDF
              </button>
              <button
                type="button"
                onClick={() => applyPresetTemplate("permission")}
                className="px-2.5 py-1 rounded-lg bg-slate-800 hover:bg-slate-700 text-purple-300 border border-purple-500/30 text-[11px]"
              >
                🔔 Notifications
              </button>
              <button
                type="button"
                onClick={() => applyPresetTemplate("security")}
                className="px-2.5 py-1 rounded-lg bg-slate-800 hover:bg-slate-700 text-emerald-300 border border-emerald-500/30 text-[11px]"
              >
                🛡️ Security
              </button>
            </div>

            <div>
              <label className="text-xs text-slate-300 block mb-1.5">Notification Title</label>
              <input
                type="text"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="e.g. Your documents are safe 🛡️"
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500"
              />
            </div>

            <div>
              <label className="text-xs text-slate-300 block mb-1.5">Message Body</label>
              <textarea
                rows={3}
                value={body}
                onChange={(e) => setBody(e.target.value)}
                placeholder="Write your notification message here. Use {{name}} to insert the recipient's name..."
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500 resize-none"
              />
              <p className="text-[11px] text-slate-500 mt-1">
                Tip: Typing <span className="text-cyan-400 font-mono">&#123;&#123;name&#125;&#125;</span> will dynamically insert the user's real name (e.g., "Hey Ridham, ...").
              </p>
            </div>

            {/* Action Button & Link Section */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
              <div>
                <label className="text-xs text-slate-300 block mb-1.5 flex items-center justify-between">
                  <span>Action Button Text (Optional)</span>
                  <span className="text-[10px] text-slate-500">Shows inside notification</span>
                </label>
                <input
                  type="text"
                  value={buttonText}
                  onChange={(e) => setButtonText(e.target.value)}
                  placeholder="e.g. ⚡ Try Zen AI or 📄 Set Default"
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500"
                />
              </div>

              <div>
                <label className="text-xs text-slate-300 block mb-1.5 flex items-center justify-between">
                  <span>Action Target URL / Deep Link (Optional)</span>
                  <span className="text-[10px] text-slate-500">Opens when tapped</span>
                </label>
                <div className="relative">
                  <Link2 className="w-4 h-4 absolute left-3 top-3 text-slate-500" />
                  <input
                    type="text"
                    value={targetUrl}
                    onChange={(e) => setTargetUrl(e.target.value)}
                    placeholder="e.g. zenvora://ai or https://..."
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl pl-9 pr-4 py-2.5 text-sm text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500 font-mono text-xs"
                  />
                </div>
              </div>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-2">
              {(["reminder", "security", "update", "general"] as const).map((type) => (
                <button
                  key={type}
                  type="button"
                  onClick={() => setActionType(type)}
                  className={`py-2 px-3 rounded-lg border text-xs capitalize transition-all ${
                    actionType === type
                      ? "bg-slate-800 border-cyan-500 text-white font-semibold"
                      : "bg-slate-950/40 border-slate-800 text-slate-400 hover:border-slate-700"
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

        {/* Right Column: Live Mobile Preview & Dispatch */}
        <div className="space-y-6">
          <div className="bg-slate-900/60 border border-slate-800 rounded-2xl p-5 backdrop-blur-sm space-y-4">
            <label className="text-xs font-semibold text-slate-400 uppercase tracking-wider block">
              Live Phone Notification Preview
            </label>

            {/* Android Heads-Up Notification Card Simulation */}
            <div className="bg-slate-950 border border-slate-800/80 rounded-2xl p-3.5 shadow-2xl space-y-2.5">
              <div className="flex items-center justify-between text-[11px] text-slate-400">
                <div className="flex items-center gap-1.5">
                  <div className="w-4 h-4 rounded bg-blue-600 flex items-center justify-center text-[10px] text-white font-bold">
                    Z
                  </div>
                  <span className="font-semibold text-slate-300">Zenvora</span>
                  <span>• now</span>
                </div>
                <span>9:41 AM</span>
              </div>
              <div>
                <h4 className="text-xs font-bold text-white">
                  {useUserNameTemplate ? title.replace(/\{\{name\}\}/gi, "Ridham") : title}
                </h4>
                <p className="text-[11px] text-slate-300 mt-0.5 line-clamp-2">
                  {useUserNameTemplate ? body.replace(/\{\{name\}\}/gi, "Ridham") : body}
                </p>
              </div>

              {/* Action Button Preview in notification */}
              {buttonText.trim() && (
                <div className="pt-1 border-t border-slate-800/60 flex items-center gap-2">
                  <div className="px-3 py-1 rounded-md bg-blue-600/30 text-blue-300 border border-blue-500/40 text-xs font-semibold flex items-center gap-1.5">
                    <span>{buttonText}</span>
                    <ExternalLink className="w-3 h-3 text-blue-400" />
                  </div>
                  {targetUrl.trim() && (
                    <span className="text-[10px] text-slate-500 font-mono truncate max-w-[120px]">
                      {targetUrl}
                    </span>
                  )}
                </div>
              )}
            </div>

            {/* Summary info */}
            <div className="text-xs text-slate-400 bg-slate-950/60 p-3 rounded-xl border border-slate-800 space-y-1">
              <div className="flex justify-between">
                <span>Target Mode:</span>
                <span className="text-white font-medium capitalize">{targetType.replace(/_/g, " ")}</span>
              </div>
              <div className="flex justify-between">
                <span>Personalization:</span>
                <span className="text-emerald-400">{useUserNameTemplate ? "Active ({{name}})" : "Disabled"}</span>
              </div>
              {buttonText.trim() && (
                <div className="flex justify-between">
                  <span>Action Button:</span>
                  <span className="text-cyan-300 font-medium">{buttonText}</span>
                </div>
              )}
            </div>

            {/* Dispatch Action Button */}
            <div className="pt-2">
              <Button
                variant="primary"
                onClick={handleSend}
                disabled={isSending}
                className="w-full flex items-center justify-center gap-2 py-3 bg-gradient-to-r from-blue-600 to-cyan-500 hover:from-blue-500 hover:to-cyan-400 font-semibold shadow-lg shadow-blue-500/20 text-sm"
              >
                <Send className="w-4 h-4" />
                {isSending ? "Dispatching..." : "Send Push Notification Now"}
              </Button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
