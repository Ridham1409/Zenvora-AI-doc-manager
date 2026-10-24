"use client";

import React, { useState, useEffect } from "react";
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
} from "lucide-react";
import { Button } from "@/components/ui/Button";

interface UserOption {
  id: string;
  displayName: string;
  email?: string;
  hasFcmToken: boolean;
  lastActiveAt?: number;
}

export default function NotificationsPage() {
  const [targetType, setTargetType] = useState<"all" | "inactive" | "specific">("all");
  const [title, setTitle] = useState("Your documents are safe with Zenvora 🛡️");
  const [body, setBody] = useState("Hey {{name}}, don't forget to organize your latest receipts and documents today!");
  const [actionType, setActionType] = useState<"general" | "reminder" | "security" | "update">("reminder");
  const [useUserNameTemplate, setUseUserNameTemplate] = useState(true);

  const [users, setUsers] = useState<UserOption[]>([]);
  const [selectedUserIds, setSelectedUserIds] = useState<string[]>([]);
  const [searchUserQuery, setSearchUserQuery] = useState("");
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
          const items: UserOption[] = (data.users || []).map((u: any) => ({
            id: u.id,
            displayName: u.customDisplayName || u.displayName || u.email?.split("@")[0] || "User " + u.id.slice(0, 5),
            email: u.email,
            hasFcmToken: Boolean(u.fcmToken),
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
  }, []);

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

  const filteredUsers = users.filter((u) => {
    const q = searchUserQuery.toLowerCase();
    return u.displayName.toLowerCase().includes(q) || (u.email && u.email.toLowerCase().includes(q));
  });

  const toggleUserSelection = (userId: string) => {
    setSelectedUserIds((prev) =>
      prev.includes(userId) ? prev.filter((id) => id !== userId) : [...prev, userId]
    );
  };

  return (
    <div className="space-y-6 max-w-5xl">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-white flex items-center gap-2.5">
            <Bell className="w-7 h-7 text-zenvora-cyan" />
            Push Notification Command Center
          </h1>
          <p className="text-sm text-slate-400 mt-1">
            Dispatch personalized, WhatsApp-style heads-up status bar notifications directly to users' devices.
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
              1. Choose Target Audience
            </label>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <button
                type="button"
                onClick={() => setTargetType("all")}
                className={`p-4 rounded-xl border text-left transition-all ${
                  targetType === "all"
                    ? "bg-blue-600/20 border-blue-500 text-white shadow-lg shadow-blue-500/10"
                    : "bg-slate-800/40 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                }`}
              >
                <Users className="w-5 h-5 mb-2 text-blue-400" />
                <div className="font-semibold text-sm">All Users</div>
                <div className="text-xs text-slate-400 mt-0.5">Broadcast to entire user base</div>
              </button>

              <button
                type="button"
                onClick={() => setTargetType("inactive")}
                className={`p-4 rounded-xl border text-left transition-all ${
                  targetType === "inactive"
                    ? "bg-amber-600/20 border-amber-500 text-white shadow-lg shadow-amber-500/10"
                    : "bg-slate-800/40 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                }`}
              >
                <Clock className="w-5 h-5 mb-2 text-amber-400" />
                <div className="font-semibold text-sm">Inactive Users</div>
                <div className="text-xs text-slate-400 mt-0.5">7+ days inactive retention</div>
              </button>

              <button
                type="button"
                onClick={() => setTargetType("specific")}
                className={`p-4 rounded-xl border text-left transition-all ${
                  targetType === "specific"
                    ? "bg-cyan-600/20 border-cyan-500 text-white shadow-lg shadow-cyan-500/10"
                    : "bg-slate-800/40 border-slate-800 text-slate-400 hover:border-slate-700 hover:text-slate-200"
                }`}
              >
                <UserCheck className="w-5 h-5 mb-2 text-cyan-400" />
                <div className="font-semibold text-sm">Specific Users</div>
                <div className="text-xs text-slate-400 mt-0.5">Select individual accounts</div>
              </button>
            </div>

            {/* Granular User Picker if 'specific' is selected */}
            {targetType === "specific" && (
              <div className="mt-4 pt-4 border-t border-slate-800 space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs text-slate-400">
                    Selected: <span className="font-bold text-white">{selectedUserIds.length}</span> user(s)
                  </span>
                  <div className="relative w-48 sm:w-64">
                    <Search className="w-3.5 h-3.5 absolute left-3 top-2.5 text-slate-500" />
                    <input
                      type="text"
                      placeholder="Search users..."
                      value={searchUserQuery}
                      onChange={(e) => setSearchUserQuery(e.target.value)}
                      className="w-full bg-slate-950 border border-slate-800 rounded-lg pl-8 pr-3 py-1.5 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-cyan-500"
                    />
                  </div>
                </div>

                <div className="max-h-48 overflow-y-auto space-y-1.5 pr-1 custom-scrollbar">
                  {filteredUsers.length === 0 ? (
                    <div className="text-center py-6 text-xs text-slate-500">No users found</div>
                  ) : (
                    filteredUsers.map((u) => {
                      const isSelected = selectedUserIds.includes(u.id);
                      return (
                        <div
                          key={u.id}
                          onClick={() => toggleUserSelection(u.id)}
                          className={`flex items-center justify-between p-2.5 rounded-lg border cursor-pointer text-xs transition-all ${
                            isSelected
                              ? "bg-cyan-950/40 border-cyan-800 text-cyan-100"
                              : "bg-slate-950/60 border-slate-800/80 text-slate-300 hover:border-slate-700"
                          }`}
                        >
                          <div className="flex items-center gap-2.5 min-w-0">
                            <input
                              type="checkbox"
                              checked={isSelected}
                              onChange={() => {}}
                              className="rounded border-slate-700 text-cyan-500 focus:ring-0 cursor-pointer"
                            />
                            <div className="truncate">
                              <span className="font-semibold text-white block truncate">{u.displayName}</span>
                              <span className="text-[10px] text-slate-400 block truncate">{u.email || u.id}</span>
                            </div>
                          </div>
                          <div>
                            {u.hasFcmToken ? (
                              <span className="px-2 py-0.5 rounded text-[10px] bg-emerald-950/60 text-emerald-400 border border-emerald-800/50">
                                🔔 Push Ready
                              </span>
                            ) : (
                              <span className="px-2 py-0.5 rounded text-[10px] bg-slate-800 text-slate-500">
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
              <label className="flex items-center gap-2 cursor-pointer text-xs text-zenvora-cyan">
                <input
                  type="checkbox"
                  checked={useUserNameTemplate}
                  onChange={(e) => setUseUserNameTemplate(e.target.checked)}
                  className="rounded border-slate-700 text-zenvora-cyan focus:ring-0 cursor-pointer"
                />
                Auto-replace <code className="bg-slate-800 px-1.5 py-0.5 rounded text-[11px] font-mono text-cyan-300">&#123;&#123;name&#125;&#125;</code> with User's Name
              </label>
            </div>

            <div>
              <label className="text-xs text-slate-300 block mb-1.5">Notification Title</label>
              <input
                type="text"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="e.g. Your documents are safe 🛡️"
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-sm text-white placeholder-slate-500 focus:outline-none focus:border-zenvora-cyan"
              />
            </div>

            <div>
              <label className="text-xs text-slate-300 block mb-1.5">Message Body</label>
              <textarea
                rows={3}
                value={body}
                onChange={(e) => setBody(e.target.value)}
                placeholder="Write your notification message here. Use {{name}} to insert the recipient's name..."
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 text-sm text-white placeholder-slate-500 focus:outline-none focus:border-zenvora-cyan resize-none"
              />
              <p className="text-[11px] text-slate-500 mt-1">
                Tip: Typing <span className="text-cyan-400 font-mono">&#123;&#123;name&#125;&#125;</span> will dynamically insert the user's real name (e.g., "Hey Ridham, ...").
              </p>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-2">
              {(["reminder", "security", "update", "general"] as const).map((type) => (
                <button
                  key={type}
                  type="button"
                  onClick={() => setActionType(type)}
                  className={`py-2 px-3 rounded-lg border text-xs capitalize transition-all ${
                    actionType === type
                      ? "bg-slate-800 border-zenvora-cyan text-white font-semibold"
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
            <div className="bg-slate-950 border border-slate-800/80 rounded-2xl p-3.5 shadow-2xl space-y-2">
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
            </div>

            {/* Dispatch Action Button */}
            <div className="pt-2">
              <Button
                variant="primary"
                onClick={handleSend}
                disabled={isSending}
                className="w-full flex items-center justify-center gap-2 py-3 bg-gradient-to-r from-blue-600 to-zenvora-cyan hover:from-blue-500 hover:to-cyan-400 font-semibold shadow-lg shadow-blue-500/20 text-sm"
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
