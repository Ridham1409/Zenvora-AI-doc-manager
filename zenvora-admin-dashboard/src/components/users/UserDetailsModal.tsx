"use client";

import React, { useEffect } from "react";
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
} from "lucide-react";
import { UserTelemetryItem, updateUserRemoteControls } from "../../lib/services/user-telemetry-store";
import { Badge } from "../ui/Badge";
import { Button } from "../ui/Button";

interface UserDetailsModalProps {
  user: UserTelemetryItem | null;
  isOpen: boolean;
  onClose: () => void;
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

export function UserDetailsModal({ user, isOpen, onClose }: UserDetailsModalProps) {
  const [isUpdating, setIsUpdating] = React.useState(false);
  const [credits, setCredits] = React.useState(user?.aiCreditsRemaining ?? 3);
  const [adsDisabled, setAdsDisabled] = React.useState(Boolean(user?.adsDisabled));
  const [customCreditsInput, setCustomCreditsInput] = React.useState("");
  const [statusMessage, setStatusMessage] = React.useState<string | null>(null);

  React.useEffect(() => {
    if (user) {
      setCredits(user.aiCreditsRemaining ?? 3);
      setAdsDisabled(Boolean(user.adsDisabled));
      setStatusMessage(null);
    }
  }, [user]);

  const handleUpdateCredits = async (newAmount: number) => {
    if (!user) return;
    setIsUpdating(true);
    try {
      await updateUserRemoteControls(user.uid, { aiCreditsRemaining: newAmount });
      setCredits(newAmount);
      setStatusMessage(`✅ AI credits updated to ${newAmount}`);
      setTimeout(() => setStatusMessage(null), 3500);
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
    } finally {
      setIsUpdating(false);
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
        <div className="relative bg-gradient-to-r from-indigo-950/60 via-slate-900 to-slate-950 border-b border-slate-800 p-6">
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
              <div className="w-16 h-16 rounded-2xl bg-indigo-600 text-white font-bold text-2xl flex items-center justify-center shadow-lg shrink-0">
                {(user.name.charAt(0) || "U").toUpperCase()}
              </div>
            )}

            <div className="space-y-1">
              <div className="flex items-center gap-2">
                <h2 className="text-lg font-bold text-white tracking-tight">{user.name}</h2>
                {user.hasReviewedOnPlayStore && (
                  <Badge variant="connected" dot={false}>
                    <span className="flex items-center gap-1">
                      <Star className="w-3 h-3 fill-amber-400 text-amber-400" />
                      Reviewed
                    </span>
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

              {user.previousPhoneNumbers && user.previousPhoneNumbers.length > 0 && (
                <div className="text-[11px] text-slate-400 mt-1 flex flex-wrap items-center gap-1.5">
                  <span className="text-slate-500 font-medium">Previous Numbers:</span>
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
          {/* Section 1: Library & Document Volumes */}
          <div>
            <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-3 flex items-center gap-2">
              <FileText className="w-4 h-4 text-cyan-400" />
              Document & Library Statistics
            </h3>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
              <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-3">
                <div className="text-[11px] text-slate-400">Total Documents</div>
                <div className="text-xl font-bold text-white mt-0.5">{user.totalDocumentsCount}</div>
                <div className="text-[10px] text-slate-500 mt-0.5">{user.totalFoldersCount} Folders</div>
              </div>

              <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-3">
                <div className="text-[11px] text-slate-400">Storage Used</div>
                <div className="text-xl font-bold text-cyan-400 mt-0.5">{formatBytes(user.storageUsedBytes)}</div>
                <div className="text-[10px] text-slate-500 mt-0.5">On-device storage</div>
              </div>

              <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-3">
                <div className="text-[11px] text-slate-400">Scanned Documents</div>
                <div className="text-xl font-bold text-indigo-400 mt-0.5">{user.scannedDocsCount}</div>
                <div className="text-[10px] text-slate-500 mt-0.5">{user.importedDocsCount} Imported</div>
              </div>

              <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-3">
                <div className="text-[11px] text-slate-400">OCR Extractions</div>
                <div className="text-xl font-bold text-emerald-400 mt-0.5">{user.ocrSuccessCount}</div>
                <div className="text-[10px] text-slate-500 mt-0.5">{user.pdfToolsUsedCount} PDF Tools</div>
              </div>

              <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-3">
                <div className="text-[11px] text-slate-400">Zen AI Credits</div>
                <div className="text-xl font-bold text-violet-400 mt-0.5">
                  {credits} Left
                </div>
                <div className="text-[10px] text-slate-500 mt-0.5">{user.zenAiQuestionsCount || user.aiCreditsUsed || 0} Questions asked</div>
              </div>

              <div className="bg-slate-900/60 border border-slate-800 rounded-xl p-3">
                <div className="text-[11px] text-slate-400">Referrals Made</div>
                <div className="text-xl font-bold text-violet-400 mt-0.5">
                  {user.totalReferralsCount || 0}
                </div>
                <div className="text-[10px] text-slate-500 mt-0.5 truncate" title={user.referredByCode ? ("Referred by: " + user.referredByCode) : "Organic User"}>
                  {user.referredByCode ? ("From: " + user.referredByCode.slice(0, 10) + "...") : "Organic User"}
                </div>
              </div>
            </div>
          </div>

          {/* Section: Admin Remote Controls (Ads Suppression & AI Credits) */}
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
              {/* Control 1: Remote Ad Suppression */}
              <div className="bg-slate-950/80 border border-slate-800 rounded-lg p-3 space-y-2">
                <div className="text-xs font-semibold text-slate-300 flex items-center justify-between">
                  <span>In-App Advertisements</span>
                  <span className={adsDisabled ? "text-amber-400 font-mono text-[11px]" : "text-emerald-400 font-mono text-[11px]"}>
                    {adsDisabled ? "Disabled (Ad-Free VIP)" : "Enabled (Normal)"}
                  </span>
                </div>
                <p className="text-[11px] text-slate-400 leading-relaxed">
                  {adsDisabled
                    ? "All ads are remotely blocked across the user's Android app in real-time."
                    : "User experiences standard banners, interstitials, and rewarded ads."}
                </p>
                <button
                  disabled={isUpdating}
                  onClick={handleToggleAds}
                  className={`w-full py-2 px-3 rounded-lg text-xs font-bold transition-all flex items-center justify-center gap-2 ${
                    adsDisabled
                      ? "bg-emerald-600 hover:bg-emerald-500 text-white"
                      : "bg-rose-600/80 hover:bg-rose-500 text-white"
                  }`}
                >
                  {adsDisabled ? "✅ Enable Ads for this User" : "🚫 Disable All Ads for this User"}
                </button>
              </div>

              {/* Control 2: AI Credit Management */}
              <div className="bg-slate-950/80 border border-slate-800 rounded-lg p-3 space-y-2">
                <div className="text-xs font-semibold text-slate-300 flex items-center justify-between">
                  <span>Zen AI Question Credits</span>
                  <span className="text-violet-400 font-bold font-mono text-xs">{credits} Credits Left</span>
                </div>
                <div className="flex items-center gap-1.5 flex-wrap">
                  <button
                    disabled={isUpdating}
                    onClick={() => handleUpdateCredits(credits + 5)}
                    className="px-2.5 py-1 rounded bg-violet-600/30 hover:bg-violet-600/50 border border-violet-500/40 text-violet-200 text-[11px] font-semibold"
                  >
                    +5 Credits
                  </button>
                  <button
                    disabled={isUpdating}
                    onClick={() => handleUpdateCredits(credits + 10)}
                    className="px-2.5 py-1 rounded bg-violet-600/30 hover:bg-violet-600/50 border border-violet-500/40 text-violet-200 text-[11px] font-semibold"
                  >
                    +10 Credits
                  </button>
                  <button
                    disabled={isUpdating}
                    onClick={() => handleUpdateCredits(credits + 50)}
                    className="px-2.5 py-1 rounded bg-violet-600/30 hover:bg-violet-600/50 border border-violet-500/40 text-violet-200 text-[11px] font-semibold"
                  >
                    +50 Credits
                  </button>
                  <button
                    disabled={isUpdating}
                    onClick={() => handleUpdateCredits(3)}
                    className="px-2.5 py-1 rounded bg-slate-800 hover:bg-slate-700 border border-slate-700 text-slate-300 text-[11px]"
                  >
                    Reset to 3
                  </button>
                </div>
                <div className="flex items-center gap-2 pt-1">
                  <input
                    type="number"
                    placeholder="Custom qty"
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

          {/* Section 2: Last Document Activity & History */}
          <div>
            <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-3 flex items-center gap-2">
              <Clock className="w-4 h-4 text-emerald-400" />
              Recent Activity & Engagement History
            </h3>
            <div className="bg-slate-900/40 border border-slate-800 rounded-xl p-4 space-y-3">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-2 border-b border-slate-800/60 text-xs">
                <span className="text-slate-400">Chelle Kyu Document Add Kryu:</span>
                <span className="font-medium text-cyan-300 mt-1 sm:mt-0">
                  {user.lastAddedDocumentTitle ? (
                    `"${user.lastAddedDocumentTitle}" (${user.lastAddedDocumentCategory || "General"})`
                  ) : (
                    <span className="text-slate-500 italic">No document added yet</span>
                  )}
                </span>
              </div>

              <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-2 border-b border-slate-800/60 text-xs">
                <span className="text-slate-400">Chelle Kyare Open Kryu (Last Active):</span>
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

          {/* Section 3: Device Model, OS & Hardware Specs */}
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

          {/* Section 4: Feature Badges (Vault, Checklists, Trash) */}
          <div className="flex flex-wrap gap-2 text-xs pt-2">
            <span className="px-3 py-1 rounded-lg bg-amber-500/10 border border-amber-500/20 text-amber-300 flex items-center gap-1.5">
              <Lock className="w-3.5 h-3.5" />
              <span>{user.vaultDocumentsCount} In Hidden Vault</span>
            </span>
            <span className="px-3 py-1 rounded-lg bg-blue-500/10 border border-blue-500/20 text-blue-300 flex items-center gap-1.5">
              <CheckSquare className="w-3.5 h-3.5" />
              <span>{user.checklistsCount} Checklists ({user.completedChecklistsCount} completed)</span>
            </span>
            <span className="px-3 py-1 rounded-lg bg-rose-500/10 border border-rose-500/20 text-rose-300 flex items-center gap-1.5">
              <Trash2 className="w-3.5 h-3.5" />
              <span>{user.recycleBinCount} In Recycle Bin</span>
            </span>
            <span className="px-3 py-1 rounded-lg bg-violet-500/10 border border-violet-500/20 text-violet-300 flex items-center gap-1.5">
              <Sparkles className="w-3.5 h-3.5" />
              <span>{user.zenAiQuestionsCount} Zen AI Questions</span>
            </span>
            {user.isDefaultPdfViewer ? (
              <span className="px-3 py-1 rounded-lg bg-emerald-500/10 border border-emerald-500/20 text-emerald-300 flex items-center gap-1.5">
                <FileText className="w-3.5 h-3.5" />
                <span>Default PDF Viewer Set</span>
              </span>
            ) : (
              <span className="px-3 py-1 rounded-lg bg-amber-500/10 border border-amber-500/20 text-amber-300 flex items-center gap-1.5">
                <FileText className="w-3.5 h-3.5" />
                <span>Not Default PDF Viewer</span>
              </span>
            )}
            {user.hasNotificationPermission || user.fcmToken ? (
              <span className="px-3 py-1 rounded-lg bg-emerald-500/10 border border-emerald-500/20 text-emerald-300 flex items-center gap-1.5">
                <Bell className="w-3.5 h-3.5" />
                <span>Notifications Enabled</span>
              </span>
            ) : (
              <span className="px-3 py-1 rounded-lg bg-rose-500/10 border border-rose-500/20 text-rose-300 flex items-center gap-1.5">
                <BellOff className="w-3.5 h-3.5" />
                <span>Notifications Disabled</span>
              </span>
            )}
          </div>

          {/* Section: Live Activity Log & Event Timeline */}
          {user.recentActivity && user.recentActivity.length > 0 && (
            <div>
              <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-3 flex items-center gap-2">
                <Activity className="w-4 h-4 text-cyan-400" />
                Live User Activity Timeline ({user.recentActivity.length} Events Logged)
              </h3>
              <div className="bg-slate-900/40 border border-slate-800 rounded-xl p-3 max-h-56 overflow-y-auto space-y-2">
                {user.recentActivity.slice().reverse().map((act, idx) => (
                  <div key={idx} className="flex items-start justify-between p-2 rounded-lg bg-slate-950/60 border border-slate-800/60 text-xs">
                    <div className="space-y-0.5">
                      <div className="font-semibold text-cyan-300 flex items-center gap-2">
                        <span className="w-1.5 h-1.5 rounded-full bg-cyan-400 shrink-0"></span>
                        {act.action}
                      </div>
                      <div className="text-slate-300 text-[11px] pl-3.5">{act.details}</div>
                    </div>
                    <span className="text-[10px] text-slate-500 font-mono shrink-0 pl-2">
                      {formatExactDate(act.timestamp)}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Technical UID */}
          <div className="p-3 bg-slate-950 border border-slate-800/80 rounded-xl text-[10px] text-slate-500 font-mono break-all">
            Firebase User UID: {user.uid}
          </div>
        </div>

        {/* Footer */}
        <div className="p-4 bg-slate-900/60 border-t border-slate-800 flex justify-end">
          <Button size="sm" variant="secondary" onClick={onClose}>
            Close
          </Button>
        </div>
      </div>
    </div>
  );
}
