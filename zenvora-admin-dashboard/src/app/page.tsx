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
  Calendar,
  Layers,
  ArrowRight,
  Eye,
  Filter,
  SlidersHorizontal,
  X,
  ArrowUpDown,
} from "lucide-react";
import { useAuth } from "../lib/auth/auth-context";
import { CONSOLE_DEEP_LINKS } from "../lib/firebase/config";
import {
  UserTelemetryItem,
  UsersSummary,
  getCachedUsers,
  loadUserTelemetry,
  subscribeUserTelemetry,
  updateUserRemoteControls,
} from "../lib/services/user-telemetry-store";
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

type FilterMode = "all" | "active24h" | "active7d" | "hasDocs" | "highDocs" | "reviewed" | "notReviewed" | "defaultPdf" | "notDefaultPdf" | "notifAllowed" | "notifDenied";
type SortOption = "lastActive" | "activeTime" | "docsCount" | "storage" | "createdAt" | "name";

export default function UserCommandCenter() {
  const { getIdToken } = useAuth();

  // Instant redirect to Google Play referral page if accessed with ?ref= or ?code=
  useEffect(() => {
    if (typeof window !== 'undefined') {
      const params = new URLSearchParams(window.location.search);
      const ref = params.get('ref') || params.get('code');
      if (ref) {
        window.location.replace('/refer?code=' + encodeURIComponent(ref));
      }
    }
  }, []);
  const [users, setUsers] = useState<UserTelemetryItem[]>(() => getCachedUsers().users);
  const [summary, setSummary] = useState<UsersSummary | null>(() => getCachedUsers().summary);
  const [loading, setLoading] = useState(() => getCachedUsers().users.length === 0);
  const [searchQuery, setSearchQuery] = useState("");
  const [filterMode, setFilterMode] = useState<FilterMode>("all");
  const [selectedDevice, setSelectedDevice] = useState<string>("all");
  const [selectedAndroidOs, setSelectedAndroidOs] = useState<string>("all");
  const [selectedAppVersion, setSelectedAppVersion] = useState<string>("all");
  const [sortBy, setSortBy] = useState<SortOption>("lastActive");
  const [showAdvancedFilters, setShowAdvancedFilters] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [selectedUser, setSelectedUser] = useState<UserTelemetryItem | null>(null);
  const [selectedUids, setSelectedUids] = useState<string[]>([]);

  const toggleSelectAll = () => {
    if (selectedUids.length === filteredUsers.length) {
      setSelectedUids([]);
    } else {
      setSelectedUids(filteredUsers.map((u) => u.uid));
    }
  };

  const toggleSelectUid = (uid: string) => {
    setSelectedUids((prev) =>
      prev.includes(uid) ? prev.filter((id) => id !== uid) : [...prev, uid]
    );
  };

  const refreshData = async (force = true) => {
    if (users.length === 0) setLoading(true);
    setError(null);
    try {
      const res = await loadUserTelemetry(getIdToken, force);
      setUsers(res.users);
      setSummary(res.summary);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Failed to load telemetry");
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

  // Unique options for dropdown filters
  const uniqueDevices = useMemo(() => {
    const set = new Set<string>();
    users.forEach((u) => {
      if (u.deviceModel) set.add(u.deviceModel);
    });
    return Array.from(set).sort();
  }, [users]);

  const uniqueAndroidVersions = useMemo(() => {
    const set = new Set<string>();
    users.forEach((u) => {
      if (u.androidVersion) set.add(u.androidVersion);
    });
    return Array.from(set).sort();
  }, [users]);

  const uniqueAppVersions = useMemo(() => {
    const set = new Set<string>();
    users.forEach((u) => {
      if (u.appVersion) set.add(u.appVersion);
    });
    return Array.from(set).sort();
  }, [users]);

  const isAnyFilterActive = useMemo(() => {
    return (
      filterMode !== "all" ||
      selectedDevice !== "all" ||
      selectedAndroidOs !== "all" ||
      selectedAppVersion !== "all" ||
      searchQuery.trim().length > 0 ||
      sortBy !== "lastActive"
    );
  }, [filterMode, selectedDevice, selectedAndroidOs, selectedAppVersion, searchQuery, sortBy]);

  const resetAllFilters = () => {
    setFilterMode("all");
    setSelectedDevice("all");
    setSelectedAndroidOs("all");
    setSelectedAppVersion("all");
    setSearchQuery("");
    setSortBy("lastActive");
  };

  const filteredUsers = useMemo(() => {
    let result = [...users];
    const now = Date.now();
    const oneDayAgo = now - 24 * 60 * 60 * 1000;
    const sevenDaysAgo = now - 7 * 24 * 60 * 60 * 1000;

    // 1. Filter by Quick Mode
    if (filterMode === "active24h") {
      result = result.filter((u) => u.lastActiveAt >= oneDayAgo);
    } else if (filterMode === "active7d") {
      result = result.filter((u) => u.lastActiveAt >= sevenDaysAgo);
    } else if (filterMode === "hasDocs") {
      result = result.filter((u) => u.totalDocumentsCount > 0);
    } else if (filterMode === "highDocs") {
      result = result.filter((u) => u.totalDocumentsCount >= 10);
    } else if (filterMode === "reviewed") {
      result = result.filter((u) => u.hasReviewedOnPlayStore);
    }

    // 2. Filter by Device
    if (selectedDevice !== "all") {
      result = result.filter((u) => u.deviceModel === selectedDevice);
    }

    // 3. Filter by Android OS
    if (selectedAndroidOs !== "all") {
      result = result.filter((u) => u.androidVersion === selectedAndroidOs);
    }

    // 4. Filter by App Version
    if (selectedAppVersion !== "all") {
      result = result.filter((u) => u.appVersion === selectedAppVersion);
    }

    // 5. Search Query
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase().trim();
      result = result.filter(
        (u) =>
          u.name.toLowerCase().includes(q) ||
          u.email.toLowerCase().includes(q) ||
          (u.phoneNumber && u.phoneNumber.toLowerCase().includes(q)) ||
          u.deviceModel.toLowerCase().includes(q) ||
          (u.lastAddedDocumentTitle && u.lastAddedDocumentTitle.toLowerCase().includes(q)) ||
          u.country.toLowerCase().includes(q) ||
          u.uid.toLowerCase().includes(q)
      );
    }

    // 6. Sorting
    result.sort((a, b) => {
      switch (sortBy) {
        case "lastActive":
          return b.lastActiveAt - a.lastActiveAt;
        case "activeTime":
          return (b.totalActiveTimeSeconds || 0) - (a.totalActiveTimeSeconds || 0);
        case "docsCount":
          return b.totalDocumentsCount - a.totalDocumentsCount;
        case "storage":
          return b.storageUsedBytes - a.storageUsedBytes;
        case "createdAt":
          return b.createdAt - a.createdAt;
        case "name":
          return a.name.localeCompare(b.name);
        default:
          return b.lastActiveAt - a.lastActiveAt;
      }
    });

    return result;
  }, [
    users,
    searchQuery,
    filterMode,
    selectedDevice,
    selectedAndroidOs,
    selectedAppVersion,
    sortBy,
  ]);

  return (
    <DashboardLayout
      title="User Command Center"
      subtitle="Accurate real-time user activity, exact engagement duration & advanced filters"
      actions={
        <div className="flex items-center gap-2">
          <Button
            size="sm"
            variant="outline"
            onClick={() => refreshData(true)}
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
          value={summary ? summary.totalUsers.toLocaleString() : users.length.toString()}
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
          subtitle="Accurate user engagement time"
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

      {/* Push Notification Command Center Quick Banner */}
      <div className="bg-gradient-to-r from-blue-900/40 via-indigo-900/30 to-slate-900/60 border border-indigo-800/60 rounded-2xl p-5 backdrop-blur-md shadow-xl flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-start sm:items-center gap-3.5">
          <div className="w-12 h-12 rounded-xl bg-blue-600/20 border border-blue-500/30 flex items-center justify-center shrink-0 text-cyan-400 shadow-md shadow-blue-500/10">
            <Bell className="w-6 h-6 animate-pulse" />
          </div>
          <div>
            <h3 className="text-base font-bold text-white flex items-center gap-2">
              Push Notification Command Center
              <span className="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-emerald-500/10 border border-emerald-500/30 text-emerald-400">
                FCM Ready
              </span>
            </h3>
            <p className="text-xs text-slate-300 mt-1 max-w-xl">
              Broadcast WhatsApp-style heads-up alerts with sound & vibration directly to users' phones. Send to all users, 7+ days inactive, or specific accounts with personalized name interpolation (<code>&#123;&#123;name&#125;&#125;</code>).
            </p>
          </div>
        </div>
        <Link href="/notifications" className="shrink-0">
          <Button
            variant="primary"
            className="flex items-center gap-2 bg-gradient-to-r from-blue-600 to-cyan-500 hover:from-blue-500 hover:to-cyan-400 text-white font-semibold shadow-lg shadow-blue-500/20 px-5 py-2.5 text-xs"
          >
            <Send className="w-4 h-4" />
            Open Notification Console
          </Button>
        </Link>
      </div>

      {/* Main Users Directory Table Card */}
      <Card glass>
        <CardHeader>
          <div className="flex flex-col gap-4 w-full">
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
              <div>
                <CardTitle className="flex items-center gap-2">
                  <Users className="w-4 h-4 text-cyan-400" />
                  Live User Telemetry Directory
                  <span className="text-xs font-normal text-slate-400">
                    ({filteredUsers.length} of {users.length} users shown)
                  </span>
                </CardTitle>
                <CardDescription>
                  Accurate time spent, device specifications, and documents. Click any row for the full profile.
                </CardDescription>
              </div>

              {/* Search & Filter Toggles */}
              <div className="flex flex-wrap items-center gap-2">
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

                {/* Advanced Filters Button */}
                <Button
                  size="sm"
                  variant={showAdvancedFilters ? "primary" : "outline"}
                  onClick={() => setShowAdvancedFilters((prev) => !prev)}
                  icon={<SlidersHorizontal className="w-3.5 h-3.5" />}
                  className="text-xs"
                >
                  Filters {isAnyFilterActive ? "• Active" : ""}
                </Button>

                {/* Reset Filters */}
                {isAnyFilterActive && (
                  <Button
                    size="sm"
                    variant="ghost"
                    onClick={resetAllFilters}
                    icon={<X className="w-3.5 h-3.5" />}
                    className="text-xs text-rose-400 hover:text-rose-300"
                  >
                    Reset
                  </Button>
                )}
              </div>
            </div>

            {/* Quick Filter Tabs */}
            <div className="flex flex-wrap items-center gap-1.5 pt-1 border-t border-slate-800/60">
              <button
                onClick={() => setFilterMode("all")}
                className={`px-3 py-1 rounded-lg text-xs font-medium transition-colors ${
                  filterMode === "all"
                    ? "bg-indigo-600 text-white"
                    : "text-slate-400 hover:text-slate-200 hover:bg-slate-900"
                }`}
              >
                All Users ({users.length})
              </button>
              <button
                onClick={() => setFilterMode("active24h")}
                className={`px-3 py-1 rounded-lg text-xs font-medium transition-colors ${
                  filterMode === "active24h"
                    ? "bg-emerald-600 text-white"
                    : "text-slate-400 hover:text-slate-200 hover:bg-slate-900"
                }`}
              >
                Active 24h ({summary?.activeToday || 0})
              </button>
              <button
                onClick={() => setFilterMode("active7d")}
                className={`px-3 py-1 rounded-lg text-xs font-medium transition-colors ${
                  filterMode === "active7d"
                    ? "bg-teal-600 text-white"
                    : "text-slate-400 hover:text-slate-200 hover:bg-slate-900"
                }`}
              >
                Active 7 Days
              </button>
              <button
                onClick={() => setFilterMode("hasDocs")}
                className={`px-3 py-1 rounded-lg text-xs font-medium transition-colors ${
                  filterMode === "hasDocs"
                    ? "bg-cyan-600 text-white"
                    : "text-slate-400 hover:text-slate-200 hover:bg-slate-900"
                }`}
              >
                With Docs ({users.filter((u) => u.totalDocumentsCount > 0).length})
              </button>
              <button
                onClick={() => setFilterMode("highDocs")}
                className={`px-3 py-1 rounded-lg text-xs font-medium transition-colors ${
                  filterMode === "highDocs"
                    ? "bg-purple-600 text-white"
                    : "text-slate-400 hover:text-slate-200 hover:bg-slate-900"
                }`}
              >
                High Docs (10+)
              </button>
              <button
                onClick={() => setFilterMode("reviewed")}
                className={`px-3 py-1 rounded-lg text-xs font-medium transition-colors flex items-center gap-1 ${
                  filterMode === "reviewed"
                    ? "bg-amber-600 text-white"
                    : "text-slate-400 hover:text-slate-200 hover:bg-slate-900"
                }`}
              >
                <Star className="w-3 h-3 fill-amber-400 text-amber-400" />
                Reviewed
              </button>
            </div>

            {/* Advanced Filters Panel (Collapsible) */}
            {showAdvancedFilters && (
              <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 gap-3 p-3.5 bg-slate-900/60 border border-slate-800 rounded-xl text-xs mt-1">
                {/* Sort Option */}
                <div className="space-y-1">
                  <label className="text-[11px] font-medium text-slate-400 flex items-center gap-1">
                    <ArrowUpDown className="w-3 h-3 text-cyan-400" />
                    Sort By:
                  </label>
                  <select
                    value={sortBy}
                    onChange={(e) => setSortBy(e.target.value as SortOption)}
                    className="w-full px-2.5 py-1.5 bg-slate-950 border border-slate-800 rounded-lg text-xs text-slate-200 focus:outline-none focus:border-cyan-500"
                  >
                    <option value="lastActive">🕒 Last Active (Recent First)</option>
                    <option value="activeTime">⏱️ Active Time (Longest)</option>
                    <option value="docsCount">📁 Document Count (Highest)</option>
                    <option value="storage">💾 Storage Used (Highest)</option>
                    <option value="createdAt">📅 Join Date (Newest)</option>
                    <option value="name">👤 Name (A to Z)</option>
                  </select>
                </div>

                {/* Device Filter */}
                <div className="space-y-1">
                  <label className="text-[11px] font-medium text-slate-400 flex items-center gap-1">
                    <Smartphone className="w-3 h-3 text-indigo-400" />
                    Device Model:
                  </label>
                  <select
                    value={selectedDevice}
                    onChange={(e) => setSelectedDevice(e.target.value)}
                    className="w-full px-2.5 py-1.5 bg-slate-950 border border-slate-800 rounded-lg text-xs text-slate-200 focus:outline-none focus:border-cyan-500"
                  >
                    <option value="all">All Devices ({uniqueDevices.length})</option>
                    {uniqueDevices.map((dev) => (
                      <option key={dev} value={dev}>
                        {dev}
                      </option>
                    ))}
                  </select>
                </div>

                {/* Android OS Filter */}
                <div className="space-y-1">
                  <label className="text-[11px] font-medium text-slate-400 flex items-center gap-1">
                    <Layers className="w-3 h-3 text-teal-400" />
                    Android OS:
                  </label>
                  <select
                    value={selectedAndroidOs}
                    onChange={(e) => setSelectedAndroidOs(e.target.value)}
                    className="w-full px-2.5 py-1.5 bg-slate-950 border border-slate-800 rounded-lg text-xs text-slate-200 focus:outline-none focus:border-cyan-500"
                  >
                    <option value="all">All Android Versions</option>
                    {uniqueAndroidVersions.map((os) => (
                      <option key={os} value={os}>
                        {os}
                      </option>
                    ))}
                  </select>
                </div>

                {/* App Version Filter */}
                <div className="space-y-1">
                  <label className="text-[11px] font-medium text-slate-400 flex items-center gap-1">
                    <Sparkles className="w-3 h-3 text-amber-400" />
                    App Version:
                  </label>
                  <select
                    value={selectedAppVersion}
                    onChange={(e) => setSelectedAppVersion(e.target.value)}
                    className="w-full px-2.5 py-1.5 bg-slate-950 border border-slate-800 rounded-lg text-xs text-slate-200 focus:outline-none focus:border-cyan-500"
                  >
                    <option value="all">All Versions</option>
                    {uniqueAppVersions.map((ver) => (
                      <option key={ver} value={ver}>
                        v{ver}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
            )}
          </div>
        </CardHeader>
        <CardContent>
          {loading && users.length === 0 ? (
            <StateView state="loading" title="Loading users from Firestore..." />
          ) : error && users.length === 0 ? (
            <StateView state="error" errorDetail={error} onRetry={() => refreshData(true)} />
          ) : filteredUsers.length === 0 ? (
            <div className="text-center py-12 text-slate-400 text-xs">
              {searchQuery || isAnyFilterActive
                ? "No users matching your active filters. Try clearing some filters."
                : "No users recorded yet. Users will appear here upon launching Zenvora."}
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-800 text-slate-400 font-semibold uppercase tracking-wider text-[10px]">
                    <th className="pb-3 pl-3 w-8">
                      <input
                        type="checkbox"
                        checked={selectedUids.length > 0 && selectedUids.length === filteredUsers.length}
                        onChange={toggleSelectAll}
                        className="rounded border-slate-700 bg-slate-900 text-indigo-500 cursor-pointer"
                        title="Select All Users"
                      />
                    </th>
                    <th className="pb-3 pl-2">User Details</th>
                    <th className="pb-3 px-3">Ketla Document</th>
                    <th className="pb-3 px-3">Chelle Kyu Document Add Kryu</th>
                    <th className="pb-3 px-3">Chelle Kyare Open Kryu</th>
                    <th className="pb-3 px-3">24h Active Time</th>
                    <th className="pb-3 px-3">Device & Version</th>
                    <th className="pb-3 px-3 text-center">Referrals</th>
                    <th className="pb-3 px-3 text-center">Ads Control</th>
                    <th className="pb-3 px-3 text-center">AI Credits</th>
                    <th className="pb-3 pr-2 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/60">
                  {filteredUsers.map((u) => {
                    const avatarBg = getAvatarColor(u.name || u.email || "Z");
                    const initial = (u.name.trim().charAt(0) || u.email.trim().charAt(0) || "Z").toUpperCase();

                    return (
                      <tr
                        key={u.uid}
                        onClick={() => setSelectedUser(u)}
                        className="hover:bg-slate-800/50 cursor-pointer transition-colors group"
                      >
                        {/* 1. User Identity (Name, Gmail, Phone) */}
                        <td className="py-3.5 pl-3 w-8" onClick={(e) => e.stopPropagation()}>
                          <input
                            type="checkbox"
                            checked={selectedUids.includes(u.uid)}
                            onChange={() => toggleSelectUid(u.uid)}
                            className="rounded border-slate-700 bg-slate-900 text-indigo-500 cursor-pointer"
                          />
                        </td>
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
                              <div className="font-semibold text-slate-100 truncate flex items-center gap-1.5 group-hover:text-cyan-300 transition-colors">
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

                        {/* 5. 24 Hours ma Ketla Time Mate Active Hata (Accurate Seconds / Minutes) */}
                        <td className="py-3.5 px-3">
                          <div className="space-y-1">
                            <div className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md bg-emerald-500/10 border border-emerald-500/20 text-emerald-300 font-semibold text-[11px]">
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
                        <td className="py-3.5 px-3">
                          <div className="space-y-0.5">
                            <div className="text-slate-200 font-medium truncate max-w-[150px] inline-flex items-center gap-1">
                              <Smartphone className="w-3.5 h-3.5 text-slate-400 shrink-0" />
                              <span className="truncate">{u.deviceModel}</span>
                            </div>
                            <div className="text-[10px] text-slate-400 flex items-center gap-1.5">
                              <span>{u.androidVersion}</span>
                              <span>•</span>
                              <span className="font-semibold text-cyan-400">v{u.appVersion}</span>
                            </div>
                          </div>
                        </td>

                        {/* 7. Referrals */}
                        <td className="py-3.5 px-3 text-center" onClick={(e) => e.stopPropagation()}>
                          <div className="space-y-0.5">
                            <div className="flex items-center justify-center gap-1 font-bold text-slate-100">
                              <span className="text-violet-400 font-mono text-sm">{u.totalReferralsCount || 0}</span>
                              <span className="text-[10px] text-slate-400 font-normal">invited</span>
                            </div>
                            {u.referredByCode ? (
                              <div className="text-[10px] text-cyan-400 font-mono truncate max-w-[110px] mx-auto" title={"Referred by: " + u.referredByCode}>
                                From: {u.referredByCode.slice(0, 6)}...
                              </div>
                            ) : (
                              <div className="text-[10px] text-slate-600 italic">Organic</div>
                            )}
                          </div>
                        </td>

                        {/* 8. 1-Click Remote Ads Toggle */}
                        <td className="py-3.5 px-3 text-center" onClick={(e) => e.stopPropagation()}>
                          <button
                            type="button"
                            onClick={async () => {
                              const next = !u.adsDisabled;
                              await updateUserRemoteControls(u.uid, { adsDisabled: next });
                            }}
                            className={`px-2.5 py-1 rounded-lg text-[11px] font-bold border transition-all inline-flex items-center gap-1 shadow-sm ${
                              u.adsDisabled
                                ? "bg-rose-950/60 border-rose-500/50 text-rose-300 hover:bg-rose-900/60"
                                : "bg-emerald-950/60 border-emerald-500/50 text-emerald-300 hover:bg-emerald-900/60"
                            }`}
                            title={u.adsDisabled ? "Click to Enable Ads for this user" : "Click to Disable All Ads (VIP)"}
                          >
                            {u.adsDisabled ? (
                              <>
                                <span>🚫</span>
                                <span>Ads OFF</span>
                              </>
                            ) : (
                              <>
                                <span>✅</span>
                                <span>Ads ON</span>
                              </>
                            )}
                          </button>
                        </td>

                        {/* 9. AI Credits Quick 1-Click Adjuster */}
                        <td className="py-3.5 px-3 text-center" onClick={(e) => e.stopPropagation()}>
                          <div className="inline-flex items-center gap-1 bg-slate-900/80 border border-slate-800 rounded-lg p-1">
                            <button
                              type="button"
                              onClick={async () => {
                                const cur = typeof u.aiCreditsRemaining === "number" ? u.aiCreditsRemaining : 1;
                                const next = Math.max(0, cur - 1);
                                await updateUserRemoteControls(u.uid, { aiCreditsRemaining: next });
                              }}
                              className="w-5 h-5 rounded bg-slate-800 hover:bg-slate-700 text-slate-300 flex items-center justify-center font-bold text-xs"
                              title="Minus 1 Credit"
                            >
                              -
                            </button>
                            <span className="font-mono font-bold text-violet-300 text-xs px-1 min-w-[20px] text-center">
                              {typeof u.aiCreditsRemaining === "number" ? u.aiCreditsRemaining : 1}
                            </span>
                            <button
                              type="button"
                              onClick={async () => {
                                const cur = typeof u.aiCreditsRemaining === "number" ? u.aiCreditsRemaining : 1;
                                const next = cur + 1;
                                await updateUserRemoteControls(u.uid, { aiCreditsRemaining: next });
                              }}
                              className="w-5 h-5 rounded bg-violet-900/50 hover:bg-violet-800 text-violet-200 flex items-center justify-center font-bold text-xs"
                              title="Add 1 Credit"
                            >
                              +
                            </button>
                            <button
                              type="button"
                              onClick={async () => {
                                const cur = typeof u.aiCreditsRemaining === "number" ? u.aiCreditsRemaining : 1;
                                const next = cur + 5;
                                await updateUserRemoteControls(u.uid, { aiCreditsRemaining: next });
                              }}
                              className="px-1.5 h-5 rounded bg-indigo-900/50 hover:bg-indigo-800 text-[10px] text-indigo-200 font-semibold flex items-center justify-center"
                              title="Add 5 Credits"
                            >
                              +5
                            </button>
                          </div>
                        </td>

                        {/* 10. Action Button */}
                        <td className="py-3.5 pr-2 text-right">
                          <button
                            onClick={(e) => {
                              e.stopPropagation();
                              setSelectedUser(u);
                            }}
                            className="px-2.5 py-1 rounded-lg bg-indigo-600/20 hover:bg-indigo-600 text-indigo-300 hover:text-white border border-indigo-500/30 text-[11px] font-medium transition-all inline-flex items-center gap-1"
                          >
                            <Eye className="w-3 h-3" />
                            <span>View All</span>
                          </button>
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

      {/* User Details Popup Modal */}
      
      {/* Floating Bulk Notification Bar */}
      {selectedUids.length > 0 && (
        <div className="fixed bottom-6 left-1/2 -translate-x-1/2 z-50 bg-slate-900/95 border border-cyan-500/60 rounded-2xl px-5 py-3 shadow-2xl backdrop-blur-md flex items-center gap-4">
          <span className="text-xs font-semibold text-white">
            {selectedUids.length} of {filteredUsers.length} users selected
          </span>
          <Link href={`/notifications?selected=${selectedUids.join(",")}`}>
            <Button size="sm" variant="primary" icon={<Bell className="w-3.5 h-3.5" />}>
              Send Notification ({selectedUids.length})
            </Button>
          </Link>
          <Button size="sm" variant="ghost" onClick={() => setSelectedUids([])}>
            Clear
          </Button>
        </div>
      )}
      <UserDetailsModal
        user={selectedUser}
        isOpen={Boolean(selectedUser)}
        onClose={() => setSelectedUser(null)}
      />
    </DashboardLayout>
  );
}
