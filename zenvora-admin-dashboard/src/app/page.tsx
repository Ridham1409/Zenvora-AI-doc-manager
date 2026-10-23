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
  Users,
  Clock,
  FileText,
  Hourglass,
  Sparkles,
  Search,
  RefreshCw,
  Phone,
  Mail,
  Smartphone,
  Folder,
  Camera,
  Download,
  ShieldCheck,
  Star,
  ExternalLink,
  Flame,
  DollarSign,
  Calendar,
  Layers,
  ArrowRight,
} from "lucide-react";
import { useAuth } from "../lib/auth/auth-context";
import { getClientFirestore } from "../lib/firebase/client";
import { collection, getDocs } from "firebase/firestore";
import { CONSOLE_DEEP_LINKS } from "../lib/firebase/config";

interface UserTelemetryItem {
  uid: string;
  name: string;
  email: string;
  phoneNumber?: string;
  photoUrl?: string;
  totalDocumentsCount: number;
  totalFoldersCount: number;
  storageUsedBytes: number;
  lastAddedDocumentTitle?: string;
  lastAddedDocumentCategory?: string;
  lastAddedDocumentAt?: number;
  lastOpenedAt?: number;
  totalActiveTimeSeconds?: number;
  dailyActiveTimeSeconds?: number;
  lastActiveDateStr?: string;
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
  totalActiveSeconds?: number;
  latestDocTitle?: string | null;
  latestDocUser?: string | null;
  latestDocTime?: number;
}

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
  if (seconds < 60) return "Just now";
  const minutes = Math.floor(seconds / 60);
  if (minutes < 60) return `${minutes}m ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours}h ago`;
  const days = Math.floor(hours / 24);
  if (days < 30) return `${days}d ago`;
  return new Date(timestamp).toLocaleDateString();
}

function formatExactDate(timestamp?: number): string {
  if (!timestamp || timestamp <= 0) return "--";
  return new Date(timestamp).toLocaleString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function formatDuration(seconds?: number): string {
  if (!seconds || seconds <= 0) return "< 1m";
  const m = Math.floor(seconds / 60);
  if (m < 60) return `${m} min${m !== 1 ? "s" : ""}`;
  const h = Math.floor(m / 60);
  const remainingM = m % 60;
  return `${h}h ${remainingM}m`;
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

export default function UserCommandCenter() {
  const { getIdToken } = useAuth();
  const [loading, setLoading] = useState(true);
  const [users, setUsers] = useState<UserTelemetryItem[]>([]);
  const [summary, setSummary] = useState<UsersSummary | null>(null);
  const [searchQuery, setSearchQuery] = useState("");
  const [filterMode, setFilterMode] = useState<"all" | "active24h" | "hasDocs">("all");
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
        let totalActiveSeconds = 0;
        let latestDocTitle: string | null = null;
        let latestDocUser: string | null = null;
        let latestDocTime: number = 0;

        const oneDayAgo = Date.now() - 24 * 60 * 60 * 1000;

        querySnapshot.forEach((doc) => {
          const d = doc.data();
          const lastActive = Number(d.lastActiveAt || d.updatedAt || 0);
          const activeSec = Number(d.totalActiveTimeSeconds || 0);

          const userItem: UserTelemetryItem = {
            uid: doc.id,
            name: d.name || "Anonymous User",
            email: d.email || "",
            phoneNumber: d.phoneNumber || "",
            photoUrl: d.photoUrl || "",
            totalDocumentsCount: Number(d.totalDocumentsCount || 0),
            totalFoldersCount: Number(d.totalFoldersCount || 0),
            storageUsedBytes: Number(d.storageUsedBytes || 0),
            lastAddedDocumentTitle: d.lastAddedDocumentTitle || undefined,
            lastAddedDocumentCategory: d.lastAddedDocumentCategory || undefined,
            lastAddedDocumentAt: d.lastAddedDocumentAt ? Number(d.lastAddedDocumentAt) : undefined,
            lastOpenedAt: d.lastOpenedAt ? Number(d.lastOpenedAt) : undefined,
            totalActiveTimeSeconds: activeSec,
            dailyActiveTimeSeconds: Number(d.dailyActiveTimeSeconds || 0),
            lastActiveDateStr: d.lastActiveDateStr || undefined,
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
          totalActiveSeconds += activeSec;

          if (userItem.lastAddedDocumentAt && userItem.lastAddedDocumentAt > latestDocTime) {
            latestDocTime = userItem.lastAddedDocumentAt;
            latestDocTitle = userItem.lastAddedDocumentTitle || "Untitled Document";
            latestDocUser = userItem.name;
          }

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
          totalActiveSeconds,
          latestDocTitle,
          latestDocUser,
          latestDocTime,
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
    let result = users;
    const oneDayAgo = Date.now() - 24 * 60 * 60 * 1000;

    if (filterMode === "active24h") {
      result = result.filter((u) => u.lastActiveAt >= oneDayAgo);
    } else if (filterMode === "hasDocs") {
      result = result.filter((u) => u.totalDocumentsCount > 0);
    }

    if (!searchQuery.trim()) return result;
    const q = searchQuery.toLowerCase().trim();
    return result.filter(
      (u) =>
        u.name.toLowerCase().includes(q) ||
        u.email.toLowerCase().includes(q) ||
        (u.phoneNumber && u.phoneNumber.toLowerCase().includes(q)) ||
        u.deviceModel.toLowerCase().includes(q) ||
        (u.lastAddedDocumentTitle && u.lastAddedDocumentTitle.toLowerCase().includes(q)) ||
        u.country.toLowerCase().includes(q)
    );
  }, [users, searchQuery, filterMode]);

  return (
    <DashboardLayout
      title="User Command Center"
      subtitle="Live user profiles, 24h active sessions, document counts & real-time telemetry"
      actions={
        <div className="flex items-center gap-2">
          <Button
            size="sm"
            variant="outline"
            onClick={fetchUsers}
            loading={loading}
            icon={<RefreshCw className="w-3.5 h-3.5" />}
          >
            Refresh Data
          </Button>
          <a
            href={CONSOLE_DEEP_LINKS.firebase}
            target="_blank"
            rel="noopener noreferrer"
            className="hidden sm:inline-flex"
          >
            <Button size="sm" variant="secondary" icon={<ExternalLink className="w-3.5 h-3.5" />}>
              Firebase Console
            </Button>
          </a>
        </div>
      }
    >
      {/* Primary KPI Metrics: Focused strictly on Users & Documents */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <MetricCard
          title="Total Users"
          value={summary ? summary.totalUsers.toLocaleString() : "--"}
          subtitle="Registered Zenvora users"
          badgeText="Live Sync"
          badgeVariant="connected"
          icon={<Users className="w-5 h-5 text-indigo-400" />}
        />
        <MetricCard
          title="Active in 24 Hours (DAU)"
          value={summary ? summary.activeToday.toLocaleString() : "--"}
          subtitle={
            summary && summary.totalUsers > 0
              ? `${Math.round((summary.activeToday / summary.totalUsers) * 100)}% of total userbase`
              : "Active today"
          }
          badgeText="24h Active"
          badgeVariant="connected"
          icon={<Clock className="w-5 h-5 text-emerald-400" />}
        />
        <MetricCard
          title="Total Documents Tracked"
          value={summary ? summary.totalDocuments.toLocaleString() : "--"}
          subtitle={`${summary?.totalFolders || 0} folders • ${formatBytes(summary?.totalStorageBytes || 0)}`}
          badgeText="Documents"
          badgeVariant="info"
          icon={<FileText className="w-5 h-5 text-cyan-400" />}
        />
        <MetricCard
          title="Total Active Time"
          value={summary ? formatDuration(summary.totalActiveSeconds) : "--"}
          subtitle="Aggregated user engagement time"
          badgeText="Engagement"
          badgeVariant="info"
          icon={<Hourglass className="w-5 h-5 text-amber-400" />}
        />
      </div>

      {/* Latest Document Activity Banner */}
      {summary?.latestDocTitle && (
        <div className="bg-gradient-to-r from-cyan-950/40 via-slate-900 to-slate-950 border border-cyan-500/30 rounded-2xl p-4 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-xl bg-cyan-500/10 border border-cyan-500/30 flex items-center justify-center text-cyan-400 shrink-0">
              <FileText className="w-5 h-5" />
            </div>
            <div className="text-xs">
              <span className="font-semibold text-white">Latest Added Document: </span>
              <span className="text-cyan-300 font-medium">"{summary.latestDocTitle}"</span>
              <span className="text-slate-400 ml-2">
                by {summary.latestDocUser || "User"} • {formatTimeAgo(summary.latestDocTime)}
              </span>
            </div>
          </div>
          <Badge variant="connected" dot>Real-time</Badge>
        </div>
      )}

      {/* Main Users Directory Table Card */}
      <Card glass>
        <CardHeader>
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 w-full">
            <div>
              <CardTitle className="flex items-center gap-2">
                <Users className="w-4 h-4 text-cyan-400" />
                Live User Telemetry Directory
              </CardTitle>
              <CardDescription>
                Track user profile (Name, Gmail, Phone), document counts, last active, and engagement time.
              </CardDescription>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              {/* Filter Tabs */}
              <div className="flex items-center bg-slate-950 border border-slate-800 rounded-lg p-0.5 text-xs">
                <button
                  onClick={() => setFilterMode("all")}
                  className={`px-3 py-1 rounded-md transition-colors ${
                    filterMode === "all"
                      ? "bg-indigo-600 text-white font-medium"
                      : "text-slate-400 hover:text-slate-200"
                  }`}
                >
                  All ({users.length})
                </button>
                <button
                  onClick={() => setFilterMode("active24h")}
                  className={`px-3 py-1 rounded-md transition-colors ${
                    filterMode === "active24h"
                      ? "bg-emerald-600 text-white font-medium"
                      : "text-slate-400 hover:text-slate-200"
                  }`}
                >
                  Active 24h ({summary?.activeToday || 0})
                </button>
                <button
                  onClick={() => setFilterMode("hasDocs")}
                  className={`px-3 py-1 rounded-md transition-colors ${
                    filterMode === "hasDocs"
                      ? "bg-cyan-600 text-white font-medium"
                      : "text-slate-400 hover:text-slate-200"
                  }`}
                >
                  With Docs ({users.filter((u) => u.totalDocumentsCount > 0).length})
                </button>
              </div>

              {/* Search Bar */}
              <div className="relative w-full sm:w-64">
                <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Search name, gmail, phone, doc..."
                  className="w-full pl-9 pr-3.5 py-1.5 bg-slate-950 border border-slate-800 rounded-lg text-xs text-slate-100 placeholder:text-slate-500 focus:outline-none focus:border-cyan-500 focus:ring-1 focus:ring-cyan-500 transition-colors"
                />
              </div>
            </div>
          </div>
        </CardHeader>
        <CardContent>
          {loading ? (
            <StateView state="loading" title="Loading users from Firestore..." />
          ) : error ? (
            <StateView state="error" errorDetail={error} onRetry={fetchUsers} />
          ) : filteredUsers.length === 0 ? (
            <div className="text-center py-12 text-slate-400 text-xs">
              {searchQuery ? "No users matching your search." : "No users recorded yet. Users will appear here upon launching Zenvora v6."}
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-800 text-slate-400 font-semibold uppercase tracking-wider text-[10px]">
                    <th className="pb-3 pl-2">User Details</th>
                    <th className="pb-3 px-3">Ketla Document</th>
                    <th className="pb-3 px-3">Chelle Kyu Document Add Kryu</th>
                    <th className="pb-3 px-3">Chelle Kyare Open Kryu</th>
                    <th className="pb-3 px-3">24h Active Time</th>
                    <th className="pb-3 pr-2 text-right">Device & Version</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/60">
                  {filteredUsers.map((u) => {
                    const avatarBg = getAvatarColor(u.name || u.email || "Z");
                    const initial = (u.name.trim().charAt(0) || u.email.trim().charAt(0) || "Z").toUpperCase();

                    return (
                      <tr key={u.uid} className="hover:bg-slate-800/30 transition-colors">
                        {/* 1. User Identity (Name, Gmail, Phone) */}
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
                            <div className="space-y-0.5 max-w-[170px] sm:max-w-xs">
                              <div className="font-semibold text-slate-100 truncate flex items-center gap-1.5">
                                <span>{u.name}</span>
                                {u.hasReviewedOnPlayStore && (
                                  <Star className="w-3 h-3 text-amber-400 fill-amber-400 shrink-0" />
                                )}
                              </div>
                              <div className="text-[11px] text-slate-300 truncate flex items-center gap-1">
                                <Mail className="w-3 h-3 text-slate-500 shrink-0" />
                                <span className="truncate">{u.email || "No Email"}</span>
                              </div>
                              {u.phoneNumber ? (
                                <div className="text-[10px] text-cyan-400 font-mono truncate flex items-center gap-1">
                                  <Phone className="w-2.5 h-2.5 text-cyan-500 shrink-0" />
                                  <span>{u.phoneNumber}</span>
                                </div>
                              ) : (
                                <div className="text-[10px] text-slate-500 italic">No Phone Number</div>
                              )}
                            </div>
                          </div>
                        </td>

                        {/* 2. Ketla Document */}
                        <td className="py-3.5 px-3">
                          <div className="space-y-1">
                            <div className="flex items-center gap-2">
                              <span className="font-bold text-slate-100 text-sm">{u.totalDocumentsCount}</span>
                              <span className="text-[11px] text-slate-400">docs</span>
                              <span className="text-slate-600">•</span>
                              <span className="font-medium text-slate-300">{u.totalFoldersCount}</span>
                              <span className="text-[11px] text-slate-400">folders</span>
                            </div>
                            <div className="flex items-center gap-2 text-[10px] text-slate-400">
                              <span className="text-emerald-400 font-mono">{u.scannedDocsCount} Scans</span>
                              <span>•</span>
                              <span className="text-cyan-400 font-mono">{u.importedDocsCount} Imports</span>
                            </div>
                            <div className="text-[10px] text-slate-500 font-mono">
                              Storage: {formatBytes(u.storageUsedBytes)}
                            </div>
                          </div>
                        </td>

                        {/* 3. Chelle Kyu Document Add Kryu */}
                        <td className="py-3.5 px-3">
                          {u.lastAddedDocumentTitle ? (
                            <div className="space-y-1 max-w-[190px]">
                              <div className="font-medium text-cyan-300 truncate text-xs flex items-center gap-1.5">
                                <FileText className="w-3.5 h-3.5 text-cyan-400 shrink-0" />
                                <span className="truncate" title={u.lastAddedDocumentTitle}>
                                  {u.lastAddedDocumentTitle}
                                </span>
                              </div>
                              <div className="flex items-center gap-1.5 text-[10px]">
                                {u.lastAddedDocumentCategory && (
                                  <span className="px-1.5 py-0.5 rounded bg-slate-800 text-slate-300 border border-slate-700">
                                    {u.lastAddedDocumentCategory}
                                  </span>
                                )}
                                <span className="text-slate-400">
                                  {formatTimeAgo(u.lastAddedDocumentAt)}
                                </span>
                              </div>
                            </div>
                          ) : (
                            <span className="text-slate-500 italic text-[11px]">No documents added yet</span>
                          )}
                        </td>

                        {/* 4. Chelle Kyare Open Kryu (Last Active) */}
                        <td className="py-3.5 px-3">
                          <div className="space-y-0.5">
                            <div className="font-semibold text-slate-200 flex items-center gap-1.5">
                              <Clock className="w-3.5 h-3.5 text-emerald-400 shrink-0" />
                              <span>{formatTimeAgo(u.lastActiveAt)}</span>
                            </div>
                            <div className="text-[10px] text-slate-500 font-mono">
                              {formatExactDate(u.lastActiveAt)}
                            </div>
                          </div>
                        </td>

                        {/* 5. 24 Hours ma Ketla Time Mate Active Hata */}
                        <td className="py-3.5 px-3">
                          <div className="space-y-1">
                            <div className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-emerald-500/10 border border-emerald-500/20 text-emerald-300 font-semibold text-[11px]">
                              <Hourglass className="w-3 h-3 text-emerald-400" />
                              <span>{formatDuration(u.dailyActiveTimeSeconds || u.totalActiveTimeSeconds)}</span>
                              <span className="text-[10px] text-emerald-400/80 font-normal">active</span>
                            </div>
                            <div className="text-[10px] text-slate-400">
                              Total: {formatDuration(u.totalActiveTimeSeconds)}
                            </div>
                          </div>
                        </td>

                        {/* 6. Device & Version */}
                        <td className="py-3.5 pr-2 text-right">
                          <div className="space-y-0.5">
                            <div className="text-slate-200 font-medium truncate max-w-[150px] inline-flex items-center gap-1">
                              <Smartphone className="w-3 h-3 text-slate-400 shrink-0" />
                              <span className="truncate">{u.deviceModel}</span>
                            </div>
                            <div className="text-[10px] text-slate-400 flex items-center justify-end gap-1.5">
                              <span>{u.androidVersion}</span>
                              <span>•</span>
                              <span className="font-semibold text-cyan-400">v{u.appVersion}</span>
                            </div>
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
