"use client";

import React, { useEffect, useState, useMemo } from "react";
import { DashboardLayout } from "../../components/layout/DashboardLayout";
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from "../../components/ui/Card";
import { MetricCard } from "../../components/ui/MetricCard";
import { Badge } from "../../components/ui/Badge";
import { Button } from "../../components/ui/Button";
import { StateView } from "../../components/ui/StateView";
import {
  Users,
  FileText,
  Folder,
  Eye,
  Camera,
  Download,
  Cpu,
  Smartphone,
  Globe,
  Search,
  RefreshCw,
  ShieldCheck,
  Star,
  Clock,
  HardDrive,
  Sparkles,
  Lock,
  CheckSquare,
  Trash2,
} from "lucide-react";
import { useAuth } from "../../lib/auth/auth-context";
import { getClientFirestore } from "../../lib/firebase/client";
import { collection, getDocs } from "firebase/firestore";

interface UserTelemetryItem {
  uid: string;
  name: string;
  email: string;
  phoneNumber?: string;
  photoUrl?: string;
  totalDocumentsCount: number;
  totalFoldersCount: number;
  storageUsedBytes: number;
  scannedDocsCount: number;
  importedDocsCount: number;
  pdfToolsUsedCount: number;
  ocrSuccessCount: number;
  adImpressionsCount: number;
  zenAiQuestionsCount: number;
  vaultDocumentsCount: number;
  checklistsCount: number;
  completedChecklistsCount: number;
  recycleBinCount: number;
  appVersion: string;
  deviceModel: string;
  androidVersion: string;
  country: string;
  language: string;
  lastActiveAt: number;
  createdAt: number;
  isPremium: boolean;
  hasReviewedOnPlayStore: boolean;
}

interface UsersSummary {
  totalUsers: number;
  totalDocuments: number;
  totalFolders: number;
  totalStorageBytes: number;
  totalScans: number;
  totalImports: number;
  totalPdfTools: number;
  totalOcr: number;
  totalAdImpressions: number;
  totalZenAiQuestions?: number;
  activeToday: number;
}

function formatBytes(bytes: number): string {
  if (bytes === 0) return "0 B";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + " " + sizes[i];
}

function formatTimeAgo(timestamp: number): string {
  if (!timestamp) return "Never";
  const seconds = Math.floor((Date.now() - timestamp) / 1000);
  if (seconds < 60) return "Just now";
  const minutes = Math.floor(seconds / 60);
  if (minutes < 60) return `${minutes}m ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours}h ago`;
  const days = Math.floor(hours / 24);
  if (days < 30) return `${days}d ago`;
  return new Date(timestamp).toLocaleDateString();
}

function getAvatarColor(name: string): string {
  const initial = (name.trim().charAt(0) || "Z").toUpperCase();
  const colors: Record<string, string> = {
    A: "bg-indigo-600",
    B: "bg-teal-600",
    C: "bg-sky-600",
    D: "bg-amber-600",
    E: "bg-rose-600",
    F: "bg-purple-600",
    G: "bg-emerald-600",
    H: "bg-orange-600",
    I: "bg-indigo-600",
    J: "bg-teal-600",
    K: "bg-sky-600",
    L: "bg-amber-600",
    M: "bg-rose-600",
    N: "bg-purple-600",
    O: "bg-emerald-600",
    P: "bg-orange-600",
    Q: "bg-indigo-600",
    R: "bg-teal-600",
    S: "bg-sky-600",
    T: "bg-amber-600",
    U: "bg-rose-600",
    V: "bg-purple-600",
    W: "bg-emerald-600",
    X: "bg-orange-600",
    Y: "bg-indigo-600",
    Z: "bg-teal-600",
  };
  return colors[initial] || "bg-indigo-600";
}

export default function UsersTelemetryPage() {
  const { getIdToken } = useAuth();
  const [loading, setLoading] = useState(true);
  const [users, setUsers] = useState<UserTelemetryItem[]>([]);
  const [summary, setSummary] = useState<UsersSummary | null>(null);
  const [searchQuery, setSearchQuery] = useState("");
  const [error, setError] = useState<string | null>(null);

  const fetchUsers = async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getIdToken();
      let usersLoaded = false;

      // 1. Try server-side API first
      try {
        const res = await fetch("/api/users", {
          headers: token ? { Authorization: `Bearer ${token}` } : {},
        });
        const data = await res.json();
        if (res.ok && data.success && Array.isArray(data.data?.users)) {
          setUsers(data.data.users);
          setSummary(data.data.summary || null);
          usersLoaded = true;
        }
      } catch (apiErr) {
        console.warn("Server API /api/users request failed, attempting direct Firestore client:", apiErr);
      }

      // 2. Direct client-side Firestore fallback
      if (!usersLoaded) {
        const db = getClientFirestore();
        const querySnapshot = await getDocs(collection(db, "users"));
        const clientUsers: UserTelemetryItem[] = [];

        let totalDocs = 0;
        let totalFolders = 0;
        let totalStorageBytes = 0;
        let totalScans = 0;
        let totalImports = 0;
        let totalPdfTools = 0;
        let totalOcr = 0;
        let totalAdImpressions = 0;
        let totalZenAiQuestions = 0;
        let activeToday = 0;
        const oneDayAgo = Date.now() - 24 * 60 * 60 * 1000;

        querySnapshot.forEach((doc) => {
          const d = doc.data();
          const lastActive = Number(d.lastActiveAt || d.updatedAt || 0);

          const userItem: UserTelemetryItem = {
            uid: doc.id,
            name: d.name || "Anonymous User",
            email: d.email || "",
            phoneNumber: d.phoneNumber || "",
            photoUrl: d.photoUrl || "",
            totalDocumentsCount: Number(d.totalDocumentsCount || 0),
            totalFoldersCount: Number(d.totalFoldersCount || 0),
            storageUsedBytes: Number(d.storageUsedBytes || 0),
            scannedDocsCount: Number(d.scannedDocsCount || 0),
            importedDocsCount: Number(d.importedDocsCount || 0),
            pdfToolsUsedCount: Number(d.pdfToolsUsedCount || 0),
            ocrSuccessCount: Number(d.ocrSuccessCount || 0),
            adImpressionsCount: Number(d.adImpressionsCount || 0),
            zenAiQuestionsCount: Number(d.zenAiQuestionsCount || 0),
            vaultDocumentsCount: Number(d.vaultDocumentsCount || 0),
            checklistsCount: Number(d.checklistsCount || 0),
            completedChecklistsCount: Number(d.completedChecklistsCount || 0),
            recycleBinCount: Number(d.recycleBinCount || 0),
            appVersion: d.appVersion || "1.0.6",
            deviceModel: d.deviceModel || "Android Device",
            androidVersion: d.androidVersion || "Android",
            country: d.country || "IN",
            language: d.language || "en",
            lastActiveAt: lastActive,
            createdAt: Number(d.createdAt || 0),
            isPremium: Boolean(d.isPremium || false),
            hasReviewedOnPlayStore: Boolean(d.hasReviewedOnPlayStore || false),
          };

          clientUsers.push(userItem);

          totalDocs += userItem.totalDocumentsCount;
          totalFolders += userItem.totalFoldersCount;
          totalStorageBytes += userItem.storageUsedBytes;
          totalScans += userItem.scannedDocsCount;
          totalImports += userItem.importedDocsCount;
          totalPdfTools += userItem.pdfToolsUsedCount;
          totalOcr += userItem.ocrSuccessCount;
          totalAdImpressions += userItem.adImpressionsCount;
          totalZenAiQuestions += userItem.zenAiQuestionsCount;

          if (lastActive >= oneDayAgo) {
            activeToday++;
          }
        });

        clientUsers.sort((a, b) => b.lastActiveAt - a.lastActiveAt);
        setUsers(clientUsers);
        setSummary({
          totalUsers: clientUsers.length,
          totalDocuments: totalDocs,
          totalFolders,
          totalStorageBytes,
          totalScans,
          totalImports,
          totalPdfTools,
          totalOcr,
          totalAdImpressions,
          totalZenAiQuestions,
          activeToday,
        });
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Failed to retrieve user telemetry.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchUsers();
  }, []);

  const filteredUsers = useMemo(() => {
    if (!searchQuery.trim()) return users;
    const q = searchQuery.toLowerCase().trim();
    return users.filter(
      (u) =>
        u.name.toLowerCase().includes(q) ||
        u.email.toLowerCase().includes(q) ||
        (u.phoneNumber && u.phoneNumber.toLowerCase().includes(q)) ||
        u.deviceModel.toLowerCase().includes(q) ||
        u.country.toLowerCase().includes(q) ||
        u.uid.toLowerCase().includes(q)
    );
  }, [users, searchQuery]);

  return (
    <DashboardLayout
      title="Users & Telemetry"
      subtitle="Real-time Firestore user profiles, document volumes, and engagement telemetry"
      actions={
        <Button
          size="sm"
          variant="outline"
          onClick={fetchUsers}
          loading={loading}
          icon={<RefreshCw className="w-3.5 h-3.5" />}
        >
          Refresh Users
        </Button>
      }
    >
      {/* Privacy Notice Banner */}
      <div className="bg-slate-900/60 border border-slate-800 rounded-2xl p-4 flex items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="w-9 h-9 rounded-xl bg-emerald-500/10 border border-emerald-500/30 flex items-center justify-center text-emerald-400 shrink-0">
            <ShieldCheck className="w-5 h-5" />
          </div>
          <div className="text-xs">
            <span className="font-semibold text-white">Sovereign On-Device Privacy Architecture:</span>
            <span className="text-slate-400 ml-1.5">
              Only anonymous counters and device telemetry are synced. Document contents, images, and OCR text remain 100% on users&apos; devices.
            </span>
          </div>
        </div>
        <Badge variant="connected" dot>Live Sync</Badge>
      </div>

      {/* KPI Metrics */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <MetricCard
          title="Total Registered Users"
          value={summary ? summary.totalUsers.toLocaleString() : "--"}
          subtitle="Users logged via Firebase Auth"
          badgeText="Growth"
          badgeVariant="connected"
          icon={<Users className="w-5 h-5 text-indigo-400" />}
        />
        <MetricCard
          title="Total Documents Tracked"
          value={summary ? summary.totalDocuments.toLocaleString() : "--"}
          subtitle={`${summary?.totalFolders || 0} folders created`}
          badgeText="Volume"
          badgeVariant="info"
          icon={<FileText className="w-5 h-5 text-cyan-400" />}
        />
        <MetricCard
          title="Active Today (24h)"
          value={summary ? summary.activeToday.toLocaleString() : "--"}
          subtitle="Users active in the last 24 hours"
          badgeText="DAU"
          badgeVariant="connected"
          icon={<Clock className="w-5 h-5 text-emerald-400" />}
        />
        <MetricCard
          title="Zen AI Inquiries"
          value={summary && summary.totalZenAiQuestions !== undefined ? summary.totalZenAiQuestions.toLocaleString() : "0"}
          subtitle="On-device & Hybrid AI questions"
          badgeText="AI Core"
          badgeVariant="info"
          icon={<Sparkles className="w-5 h-5 text-violet-400" />}
        />
        <MetricCard
          title="Ad Impressions"
          value={summary ? summary.totalAdImpressions.toLocaleString() : "--"}
          subtitle="Waterfall banner & fullscreen ads"
          badgeText="Monetization"
          badgeVariant="info"
          icon={<Eye className="w-5 h-5 text-amber-400" />}
        />
      </div>

      {/* Main Users Table Card */}
      <Card glass>
        <CardHeader>
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 w-full">
            <div>
              <CardTitle className="flex items-center gap-2">
                <Users className="w-4 h-4 text-cyan-400" />
                Active User Telemetry Directory
              </CardTitle>
              <CardDescription>
                Live Firestore telemetry for Zenvora Android app users.
              </CardDescription>
            </div>

            {/* Search Input */}
            <div className="relative w-full sm:w-72">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search by name, email, device..."
                className="w-full pl-9 pr-3.5 py-1.5 bg-slate-950 border border-slate-800 rounded-lg text-xs text-slate-100 placeholder:text-slate-500 focus:outline-none focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500 transition-colors"
              />
            </div>
          </div>
        </CardHeader>
        <CardContent>
          {loading ? (
            <StateView state="loading" title="Querying Firestore user collection..." />
          ) : error ? (
            <StateView state="error" errorDetail={error} onRetry={fetchUsers} />
          ) : filteredUsers.length === 0 ? (
            <div className="text-center py-12 text-slate-400 text-xs">
              {searchQuery ? "No users matching your search." : "No users recorded in Firestore yet. Users will appear here upon launching Zenvora."}
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-800 text-slate-400 font-semibold uppercase tracking-wider text-[10px]">
                    <th className="pb-3 pl-2">User</th>
                    <th className="pb-3 px-3">Library Stats</th>
                    <th className="pb-3 px-3">Feature Usage</th>
                    <th className="pb-3 px-3">Device & OS</th>
                    <th className="pb-3 px-3">Ad Impressions</th>
                    <th className="pb-3 pr-2 text-right">Last Active</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/60">
                  {filteredUsers.map((u) => {
                    const avatarBg = getAvatarColor(u.name || u.email || "Z");
                    const initial = (u.name.trim().charAt(0) || u.email.trim().charAt(0) || "Z").toUpperCase();

                    return (
                      <tr key={u.uid} className="hover:bg-slate-800/30 transition-colors">
                        {/* User Identity */}
                        <td className="py-3.5 pl-2">
                          <div className="flex items-center gap-3">
                            {u.photoUrl ? (
                              <img
                                src={u.photoUrl}
                                alt={u.name}
                                className="w-9 h-9 rounded-xl object-cover shrink-0 border border-slate-700"
                              />
                            ) : (
                              <div
                                className={`w-9 h-9 rounded-xl ${avatarBg} text-white font-bold flex items-center justify-center shrink-0 shadow-sm shadow-black/40`}
                              >
                                {initial}
                              </div>
                            )}
                            <div className="space-y-0.5 max-w-[160px] sm:max-w-xs">
                              <div className="font-semibold text-slate-100 truncate flex items-center gap-1.5">
                                <span>{u.name}</span>
                                {u.hasReviewedOnPlayStore && (
                                  <Star className="w-3 h-3 text-amber-400 fill-amber-400 shrink-0" />
                                )}
                              </div>
                              <div className="text-[11px] text-slate-400 truncate">{u.email || "No Email"}</div>
                              {u.phoneNumber && (
                                <div className="text-[10px] text-cyan-400 font-mono truncate">{u.phoneNumber}</div>
                              )}
                            </div>
                          </div>
                        </td>

                        {/* Library Stats */}
                        <td className="py-3.5 px-3">
                          <div className="space-y-1">
                            <div className="flex items-center gap-2">
                              <span className="font-semibold text-slate-200">{u.totalDocumentsCount}</span>
                              <span className="text-[11px] text-slate-400">docs</span>
                              <span className="text-slate-600">•</span>
                              <span className="font-semibold text-slate-200">{u.totalFoldersCount}</span>
                              <span className="text-[11px] text-slate-400">folders</span>
                            </div>
                            <div className="text-[10px] text-slate-500 font-mono">
                              Storage: {formatBytes(u.storageUsedBytes)}
                            </div>
                          </div>
                        </td>

                        {/* Feature Usage */}
                        <td className="py-3.5 px-3">
                          <div className="flex flex-wrap gap-1.5 text-[10px] max-w-xs">
                            <span className="px-2 py-0.5 rounded-md bg-indigo-500/10 text-indigo-300 border border-indigo-500/20 font-mono">
                              {u.scannedDocsCount} Scanned
                            </span>
                            <span className="px-2 py-0.5 rounded-md bg-cyan-500/10 text-cyan-300 border border-cyan-500/20 font-mono">
                              {u.importedDocsCount} Imported
                            </span>
                            <span className="px-2 py-0.5 rounded-md bg-emerald-500/10 text-emerald-300 border border-emerald-500/20 font-mono">
                              {u.ocrSuccessCount} OCR
                            </span>
                            <span className="px-2 py-0.5 rounded-md bg-purple-500/10 text-purple-300 border border-purple-500/20 font-mono">
                              {u.pdfToolsUsedCount} Tools
                            </span>
                            {u.zenAiQuestionsCount > 0 && (
                              <span className="px-2 py-0.5 rounded-md bg-violet-500/10 text-violet-300 border border-violet-500/20 font-mono flex items-center gap-1">
                                <Sparkles className="w-2.5 h-2.5" />
                                {u.zenAiQuestionsCount} Zen AI
                              </span>
                            )}
                            {u.vaultDocumentsCount > 0 && (
                              <span className="px-2 py-0.5 rounded-md bg-amber-500/10 text-amber-300 border border-amber-500/20 font-mono flex items-center gap-1">
                                <Lock className="w-2.5 h-2.5" />
                                {u.vaultDocumentsCount} In Vault
                              </span>
                            )}
                            {u.checklistsCount > 0 && (
                              <span className="px-2 py-0.5 rounded-md bg-blue-500/10 text-blue-300 border border-blue-500/20 font-mono flex items-center gap-1">
                                <CheckSquare className="w-2.5 h-2.5" />
                                {u.checklistsCount} Checklists
                              </span>
                            )}
                            {u.recycleBinCount > 0 && (
                              <span className="px-2 py-0.5 rounded-md bg-rose-500/10 text-rose-300 border border-rose-500/20 font-mono flex items-center gap-1">
                                <Trash2 className="w-2.5 h-2.5" />
                                {u.recycleBinCount} Trash
                              </span>
                            )}
                          </div>
                        </td>

                        {/* Device & OS */}
                        <td className="py-3.5 px-3">
                          <div className="space-y-0.5">
                            <div className="text-slate-200 font-medium truncate max-w-[140px] flex items-center gap-1.5">
                              <Smartphone className="w-3.5 h-3.5 text-slate-400 shrink-0" />
                              <span>{u.deviceModel}</span>
                            </div>
                            <div className="text-[10px] text-slate-400 flex items-center gap-2">
                              <span>{u.androidVersion}</span>
                              <span>•</span>
                              <span className="font-mono text-cyan-400">{u.country || "IN"}</span>
                            </div>
                          </div>
                        </td>

                        {/* Ads Watched */}
                        <td className="py-3.5 px-3">
                          <div className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-amber-500/10 border border-amber-500/20 text-amber-300 font-semibold text-[11px]">
                            <Eye className="w-3 h-3 text-amber-400" />
                            <span>{u.adImpressionsCount}</span>
                          </div>
                        </td>

                        {/* Last Active */}
                        <td className="py-3.5 pr-2 text-right">
                          <div className="space-y-0.5">
                            <div className="text-slate-200 font-medium">{formatTimeAgo(u.lastActiveAt)}</div>
                            <div className="text-[10px] text-slate-500">v{u.appVersion}</div>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </CardContent>
      </Card>
    </DashboardLayout>
  );
}
