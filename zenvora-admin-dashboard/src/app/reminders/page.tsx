"use client";

import React, { useEffect, useState, useMemo } from "react";
import { DashboardLayout } from "../../components/layout/DashboardLayout";
import { Card } from "../../components/ui/Card";
import { Badge } from "../../components/ui/Badge";
import { Button } from "../../components/ui/Button";
import {
  Bell,
  Calendar,
  Clock,
  AlertTriangle,
  CheckCircle,
  Search,
  RefreshCw,
  Send,
  FileText,
  Users,
  X,
  ArrowUpDown,
  Filter,
  Car,
  ShieldCheck,
  Plane,
  FileCheck,
  ExternalLink,
  MessageCircle,
  Phone,
  Gift,
  Sparkles,
  ChevronRight,
} from "lucide-react";
import { useAuth } from "../../lib/auth/auth-context";
import {
  UserTelemetryItem,
  getCachedUsers,
  loadUserTelemetry,
  subscribeUserTelemetry,
} from "../../lib/services/user-telemetry-store";

export interface ReminderRecord {
  uid: string;
  userName: string;
  userEmail: string;
  userPhone: string;
  documentTitle: string;
  reminderType: string;
  expiryDateFormatted: string;
  expiryTimestamp: number;
  daysRemaining: number;
  isPinnedToHome?: boolean;
  createdAt: number;
  reminderId: string;
}

function getDaysRemaining(expiryTs: number): number {
  return Math.ceil((expiryTs - Date.now()) / (1000 * 60 * 60 * 24));
}

function getDaysBadgeColor(days: number): string {
  if (days < 0) return "bg-rose-950/80 text-rose-300 border-rose-700/80";
  if (days <= 1) return "bg-red-950 text-red-300 border-red-600 animate-pulse";
  if (days <= 3) return "bg-orange-950 text-orange-300 border-orange-600";
  if (days <= 7) return "bg-amber-950 text-amber-300 border-amber-600";
  if (days <= 15) return "bg-yellow-950 text-yellow-300 border-yellow-600";
  return "bg-emerald-950 text-emerald-300 border-emerald-700";
}

function getDaysLabel(days: number): string {
  if (days < 0) return `Expired ${Math.abs(days)}d ago`;
  if (days === 0) return "Expires TODAY";
  if (days === 1) return "Expires TOMORROW";
  return `${days}d remaining`;
}

function getReminderCategory(type: string, title: string): { label: string; icon: any; colorClass: string; badge: string } {
  const t = (type + " " + title).toUpperCase();
  if (t.includes("INSURANCE") || t.includes("POLICY") || t.includes("CAR") || t.includes("BIKE") || t.includes("VEHICLE")) {
    return { label: "Insurance", icon: Car, colorClass: "text-blue-400 bg-blue-950/40 border-blue-700/60", badge: "Vehicle Insurance" };
  }
  if (t.includes("LICENSE") || t.includes("LICENCE") || t.includes("DL") || t.includes("SARATHI")) {
    return { label: "Driving License", icon: ShieldCheck, colorClass: "text-purple-400 bg-purple-950/40 border-purple-700/60", badge: "Driving License" };
  }
  if (t.includes("PASSPORT") || t.includes("VISA")) {
    return { label: "Passport / Travel", icon: Plane, colorClass: "text-emerald-400 bg-emerald-950/40 border-emerald-700/60", badge: "Passport / Visa" };
  }
  if (t.includes("PUC") || t.includes("EMISSION") || t.includes("POLLUTION")) {
    return { label: "PUC Pollution", icon: FileCheck, colorClass: "text-cyan-400 bg-cyan-950/40 border-cyan-700/60", badge: "PUC Emission" };
  }
  return { label: "Official Document", icon: FileText, colorClass: "text-slate-300 bg-slate-900 border-slate-700", badge: type || "Document" };
}

type SortMode = "daysRemaining" | "userName" | "createdAt" | "title";
type CategoryFilter = "all" | "urgent_7d" | "urgent_30d" | "insurance" | "license" | "passport" | "expired";

interface PartnerPreset {
  id: string;
  name: string;
  title: string;
  body: string;
  buttonText: string;
  targetUrl: string;
  tag: string;
}

const PARTNER_PRESETS: PartnerPreset[] = [
  {
    id: "acko_insurance",
    name: "🚗 ACKO Car & Bike Insurance (Save Up to 85%)",
    title: "🚗 Car Insurance Expiring? Save up to 85% with ACKO!",
    body: "Renew your vehicle policy online in 2 mins with instant policy issuance & zero physical paperwork. Tap to claim!",
    buttonText: "Renew on ACKO",
    targetUrl: "https://www.acko.com/",
    tag: "Insurance Deal",
  },
  {
    id: "parivahan_license",
    name: "🪪 Parivahan Sarathi (Driving License Renewal)",
    title: "🪪 Driving License Expiry Alert — Parivahan Portal",
    body: "Your Driving License validity is ending soon. Apply for renewal online via Parivahan Sarathi to avoid fines.",
    buttonText: "Open Parivahan",
    targetUrl: "https://parivahan.gov.in/",
    tag: "Govt Portal",
  },
  {
    id: "passport_seva",
    name: "✈️ Passport Seva (Renewal & Re-issue)",
    title: "✈️ Passport Expiry Alert — Passport Seva Portal",
    body: "Your passport validity ends soon. Book your renewal slot on Passport Seva before your upcoming international trip.",
    buttonText: "Passport Seva",
    targetUrl: "https://www.passportindia.gov.in/",
    tag: "Govt Portal",
  },
  {
    id: "puc_renewal",
    name: "🌿 PUC Certificate Expiry Alert",
    title: "🌿 PUC Certificate Expiring Soon!",
    body: "Get your vehicle emissions tested at the nearest testing center to avoid Rs. 10,000 traffic penalty.",
    buttonText: "View in Zenvora",
    targetUrl: "zenvora://reminders",
    tag: "Compliance",
  },
];

export default function RemindersPage() {
  const { getIdToken } = useAuth();
  const [users, setUsers] = useState<UserTelemetryItem[]>(() => getCachedUsers().users);
  const [serverReminders, setServerReminders] = useState<ReminderRecord[]>([]);
  const [loading, setLoading] = useState(() => getCachedUsers().users.length === 0);
  const [search, setSearch] = useState("");
  const [sortBy, setSortBy] = useState<SortMode>("daysRemaining");
  const [categoryFilter, setCategoryFilter] = useState<CategoryFilter>("all");
  const [actionFeedback, setActionFeedback] = useState<string | null>(null);
  const [isSendingNudge, setIsSendingNudge] = useState<string | null>(null);

  // Partner Deal Modal State
  const [partnerModalItem, setPartnerModalItem] = useState<ReminderRecord | null>(null);
  const [selectedPresetId, setSelectedPresetId] = useState<string>("acko_insurance");
  const [customTitle, setCustomTitle] = useState("");
  const [customBody, setCustomBody] = useState("");
  const [customButton, setCustomButton] = useState("");
  const [customUrl, setCustomUrl] = useState("");
  const [isSendingPartnerDeal, setIsSendingPartnerDeal] = useState(false);

  const refreshData = async (force = true) => {
    if (users.length === 0) setLoading(true);
    try {
      const [telemetryRes] = await Promise.all([
        loadUserTelemetry(getIdToken, force),
        fetchServerReminders(),
      ]);
      setUsers(telemetryRes.users);
    } catch (err) {
      console.error("Failed to load reminders data:", err);
    } finally {
      setLoading(false);
    }
  };

  const fetchServerReminders = async () => {
    try {
      const token = await getIdToken();
      const res = await fetch("/api/reminders", {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      if (res.ok) {
        const data = await res.json();
        if (data.success && Array.isArray(data.data?.reminders)) {
          setServerReminders(data.data.reminders);
        }
      }
    } catch (err) {
      console.warn("Server reminders fetch error:", err);
    }
  };

  useEffect(() => {
    const unsub = subscribeUserTelemetry((u) => setUsers(u));
    refreshData(false);
    return () => unsub();
  }, []);

  // Merge server-side reminders with user-telemetry in-memory reminders
  const allReminders = useMemo<ReminderRecord[]>(() => {
    const map = new Map<string, ReminderRecord>();

    // 1. From server API endpoint
    serverReminders.forEach((r) => {
      map.set(r.reminderId, r);
    });

    // 2. From users telemetry store
    users.forEach((u) => {
      const reminders = u.activeReminders;
      if (reminders && Array.isArray(reminders)) {
        reminders.forEach((r) => {
          const expTs = Number(r.expiryTimestamp || 0);
          if (expTs > 0) {
            const key = r.reminderId || `${u.uid}-${r.documentTitle}`;
            if (!map.has(key)) {
              map.set(key, {
                uid: u.uid,
                userName: u.name || "Anonymous User",
                userEmail: u.email || "",
                userPhone: u.phoneNumber || "",
                documentTitle: r.documentTitle || "Untitled Document",
                reminderType: r.reminderType || "CUSTOM",
                expiryDateFormatted: r.expiryDateFormatted || new Date(expTs).toLocaleDateString(),
                expiryTimestamp: expTs,
                daysRemaining: getDaysRemaining(expTs),
                isPinnedToHome: Boolean(r.isPinnedToHome),
                createdAt: Number(r.createdAt || 0),
                reminderId: key,
              });
            }
          }
        });
      }
    });

    return Array.from(map.values());
  }, [users, serverReminders]);

  // Metric counts
  const countUrgent7d = useMemo(() => allReminders.filter((r) => r.daysRemaining >= 0 && r.daysRemaining <= 7).length, [allReminders]);
  const countUrgent30d = useMemo(() => allReminders.filter((r) => r.daysRemaining >= 0 && r.daysRemaining <= 30).length, [allReminders]);
  const countInsurance = useMemo(() => allReminders.filter((r) => (r.reminderType + " " + r.documentTitle).toLowerCase().includes("insurance") || (r.reminderType + " " + r.documentTitle).toLowerCase().includes("car") || (r.reminderType + " " + r.documentTitle).toLowerCase().includes("bike")).length, [allReminders]);
  const countLicenses = useMemo(() => allReminders.filter((r) => (r.reminderType + " " + r.documentTitle).toLowerCase().includes("license") || (r.reminderType + " " + r.documentTitle).toLowerCase().includes("licence") || (r.reminderType + " " + r.documentTitle).toLowerCase().includes("passport")).length, [allReminders]);
  const countExpired = useMemo(() => allReminders.filter((r) => r.daysRemaining < 0).length, [allReminders]);

  // Filtered & sorted
  const filtered = useMemo(() => {
    const q = search.toLowerCase().trim();
    return allReminders
      .filter((r) => {
        if (q) {
          const hit =
            r.userName.toLowerCase().includes(q) ||
            r.userEmail.toLowerCase().includes(q) ||
            r.userPhone.toLowerCase().includes(q) ||
            r.documentTitle.toLowerCase().includes(q) ||
            r.reminderType.toLowerCase().includes(q) ||
            r.expiryDateFormatted.toLowerCase().includes(q);
          if (!hit) return false;
        }

        const cat = (r.reminderType + " " + r.documentTitle).toLowerCase();
        if (categoryFilter === "urgent_7d") return r.daysRemaining >= 0 && r.daysRemaining <= 7;
        if (categoryFilter === "urgent_30d") return r.daysRemaining >= 0 && r.daysRemaining <= 30;
        if (categoryFilter === "insurance") return cat.includes("insurance") || cat.includes("car") || cat.includes("bike");
        if (categoryFilter === "license") return cat.includes("license") || cat.includes("licence");
        if (categoryFilter === "passport") return cat.includes("passport") || cat.includes("visa");
        if (categoryFilter === "expired") return r.daysRemaining < 0;
        return true;
      })
      .sort((a, b) => {
        if (sortBy === "daysRemaining") return a.daysRemaining - b.daysRemaining;
        if (sortBy === "userName") return a.userName.localeCompare(b.userName);
        if (sortBy === "title") return a.documentTitle.localeCompare(b.documentTitle);
        if (sortBy === "createdAt") return b.createdAt - a.createdAt;
        return 0;
      });
  }, [allReminders, search, categoryFilter, sortBy]);

  // 1-Click Renewal Nudge
  const handleNudgeUser = async (r: ReminderRecord) => {
    setIsSendingNudge(r.reminderId);
    try {
      const token = await getIdToken();
      const docLabel = r.documentTitle.length > 25 ? r.documentTitle.slice(0, 25) + "..." : r.documentTitle;
      const dLabel = getDaysLabel(r.daysRemaining);
      const res = await fetch("/api/notifications/send", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: JSON.stringify({
          title: `⚠️ Document Expiry Alert — ${dLabel}`,
          body: `Hi ${r.userName}, your "${docLabel}" expires on ${r.expiryDateFormatted}. Renew it in time to avoid penalties!`,
          targetType: "specific",
          targetUserIds: [r.uid],
          buttonText: "View Document",
          targetUrl: "zenvora://home",
          useUserNameTemplate: false,
        }),
      });
      const data = await res.json();
      if (res.ok && data.success) {
        setActionFeedback(`✅ Renewal nudge sent to ${r.userName} for "${r.documentTitle}"!`);
      } else {
        setActionFeedback(`❌ Failed: ${data.error || "Unknown error"}`);
      }
    } catch (err: any) {
      setActionFeedback(`❌ Error: ${err.message}`);
    } finally {
      setIsSendingNudge(null);
      setTimeout(() => setActionFeedback(null), 4000);
    }
  };

  // Open Partner Deal Modal
  const openPartnerDealModal = (r: ReminderRecord) => {
    setPartnerModalItem(r);
    const cat = (r.reminderType + " " + r.documentTitle).toLowerCase();
    let defaultPreset = PARTNER_PRESETS[0]; // Acko by default
    if (cat.includes("license") || cat.includes("licence")) {
      defaultPreset = PARTNER_PRESETS[1];
    } else if (cat.includes("passport")) {
      defaultPreset = PARTNER_PRESETS[2];
    } else if (cat.includes("puc") || cat.includes("pollution")) {
      defaultPreset = PARTNER_PRESETS[3];
    }

    setSelectedPresetId(defaultPreset.id);
    setCustomTitle(defaultPreset.title);
    setCustomBody(defaultPreset.body.replace("{{name}}", r.userName));
    setCustomButton(defaultPreset.buttonText);
    setCustomUrl(defaultPreset.targetUrl);
  };

  const handleSelectPreset = (preset: PartnerPreset) => {
    setSelectedPresetId(preset.id);
    setCustomTitle(preset.title);
    setCustomBody(preset.body.replace("{{name}}", partnerModalItem?.userName || "there"));
    setCustomButton(preset.buttonText);
    setCustomUrl(preset.targetUrl);
  };

  const handleSendPartnerDeal = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!partnerModalItem) return;
    setIsSendingPartnerDeal(true);

    try {
      const token = await getIdToken();
      const res = await fetch("/api/notifications/send", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: JSON.stringify({
          title: customTitle,
          body: customBody,
          targetType: "specific",
          targetUserIds: [partnerModalItem.uid],
          buttonText: customButton,
          targetUrl: customUrl,
          bannerStyle: "banner",
        }),
      });

      const data = await res.json();
      if (res.ok && data.success) {
        setActionFeedback(`🎉 Partner deal sent to ${partnerModalItem.userName}!`);
        setPartnerModalItem(null);
      } else {
        setActionFeedback(`❌ Failed: ${data.error || "Unknown error"}`);
      }
    } catch (err: any) {
      setActionFeedback(`❌ Error: ${err.message}`);
    } finally {
      setIsSendingPartnerDeal(false);
      setTimeout(() => setActionFeedback(null), 4000);
    }
  };

  return (
    <DashboardLayout title="Expiry Reminders & Partner Deals" subtitle="Live tracking of every user document expiration & partner renewal offers">
      <div className="space-y-6 max-w-7xl mx-auto">
        {/* Top Header */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-3 border-b border-slate-800">
          <div>
            <div className="flex items-center gap-2">
              <span className="w-2 h-2 rounded-full bg-amber-400 animate-ping" />
              <span className="text-[11px] font-bold text-amber-400 uppercase tracking-wider">
                Live Document Expiries & Deals Hub
              </span>
            </div>
            <h1 className="text-xl font-black text-white mt-0.5 tracking-tight">
              User Document Expirations ({allReminders.length})
            </h1>
            <p className="text-xs text-slate-400">
              Track upcoming renewal dates across all users. Send 1-click push nudges or offer high-converting partner discounts (ACKO, Parivahan, etc.).
            </p>
          </div>

          <div className="flex items-center gap-2">
            <Button
              variant="secondary"
              size="sm"
              onClick={() => refreshData(true)}
              disabled={loading}
              className="flex items-center gap-1.5"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin text-cyan-400" : ""}`} />
              <span>Sync All</span>
            </Button>
          </div>
        </div>

        {/* Action Toast Feedback */}
        {actionFeedback && (
          <div className="p-3.5 rounded-xl bg-cyan-950/90 border border-cyan-500/60 text-cyan-200 text-xs font-semibold shadow-xl flex items-center justify-between animate-fade-in">
            <span>{actionFeedback}</span>
            <button onClick={() => setActionFeedback(null)} className="text-cyan-400 hover:text-white">
              <X className="w-4 h-4" />
            </button>
          </div>
        )}

        {/* 5-Column Executive Stat Strip */}
        <div className="grid grid-cols-2 md:grid-cols-5 gap-3">
          <div className="bg-slate-900/80 border border-slate-800 rounded-2xl p-4 shadow-sm">
            <div className="text-[11px] font-semibold text-slate-400 flex items-center justify-between">
              <span>All Active Reminders</span>
              <Bell className="w-4 h-4 text-cyan-400" />
            </div>
            <div className="text-2xl font-black text-white mt-1.5 font-mono">{allReminders.length}</div>
            <div className="text-[10px] text-slate-400 mt-1">across {new Set(allReminders.map((r) => r.uid)).size} registered users</div>
          </div>

          <div className="bg-red-950/40 border border-red-800/60 rounded-2xl p-4 shadow-sm">
            <div className="text-[11px] font-bold text-red-300 flex items-center justify-between">
              <span>🚨 Expiring in 7 Days</span>
              <AlertTriangle className="w-4 h-4 text-red-400" />
            </div>
            <div className="text-2xl font-black text-red-200 mt-1.5 font-mono">{countUrgent7d}</div>
            <div className="text-[10px] text-red-400 mt-1">Immediate action needed</div>
          </div>

          <div className="bg-amber-950/30 border border-amber-800/50 rounded-2xl p-4 shadow-sm">
            <div className="text-[11px] font-bold text-amber-300 flex items-center justify-between">
              <span>⏳ Expiring in 30 Days</span>
              <Clock className="w-4 h-4 text-amber-400" />
            </div>
            <div className="text-2xl font-black text-amber-200 mt-1.5 font-mono">{countUrgent30d}</div>
            <div className="text-[10px] text-amber-400/80 mt-1">Within this month</div>
          </div>

          <div className="bg-blue-950/40 border border-blue-800/60 rounded-2xl p-4 shadow-sm">
            <div className="text-[11px] font-bold text-blue-300 flex items-center justify-between">
              <span>🚗 Vehicle Insurance</span>
              <Car className="w-4 h-4 text-blue-400" />
            </div>
            <div className="text-2xl font-black text-blue-200 mt-1.5 font-mono">{countInsurance}</div>
            <div className="text-[10px] text-blue-400 mt-1">ACKO monetization targets</div>
          </div>

          <div className="bg-rose-950/30 border border-rose-800/50 rounded-2xl p-4 shadow-sm col-span-2 md:col-span-1">
            <div className="text-[11px] font-bold text-rose-300 flex items-center justify-between">
              <span>⚠️ Expired Past Due</span>
              <AlertTriangle className="w-4 h-4 text-rose-400" />
            </div>
            <div className="text-2xl font-black text-rose-300 mt-1.5 font-mono">{countExpired}</div>
            <div className="text-[10px] text-rose-400/80 mt-1">Ready for re-activation</div>
          </div>
        </div>

        {/* Filter Pills Bar */}
        <div className="flex items-center gap-2 overflow-x-auto pb-1 scrollbar-none">
          <button
            onClick={() => setCategoryFilter("all")}
            className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              categoryFilter === "all"
                ? "bg-cyan-600 text-white shadow-md shadow-cyan-900/40"
                : "bg-slate-900 text-slate-400 hover:text-white border border-slate-800"
            }`}
          >
            <Bell className="w-3.5 h-3.5" />
            <span>All Expiries ({allReminders.length})</span>
          </button>

          <button
            onClick={() => setCategoryFilter("urgent_7d")}
            className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              categoryFilter === "urgent_7d"
                ? "bg-red-600 text-white shadow-md shadow-red-900/40"
                : "bg-red-950/30 text-red-300 border border-red-800/50 hover:bg-red-900/40"
            }`}
          >
            <AlertTriangle className="w-3.5 h-3.5" />
            <span>🚨 Urgent 7 Days ({countUrgent7d})</span>
          </button>

          <button
            onClick={() => setCategoryFilter("insurance")}
            className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              categoryFilter === "insurance"
                ? "bg-blue-600 text-white shadow-md shadow-blue-900/40"
                : "bg-blue-950/30 text-blue-300 border border-blue-800/50 hover:bg-blue-900/40"
            }`}
          >
            <Car className="w-3.5 h-3.5" />
            <span>🚗 Vehicle Insurance ({countInsurance})</span>
          </button>

          <button
            onClick={() => setCategoryFilter("license")}
            className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              categoryFilter === "license"
                ? "bg-purple-600 text-white shadow-md shadow-purple-900/40"
                : "bg-purple-950/30 text-purple-300 border border-purple-800/50 hover:bg-purple-900/40"
            }`}
          >
            <ShieldCheck className="w-3.5 h-3.5" />
            <span>🪪 Driving Licenses</span>
          </button>

          <button
            onClick={() => setCategoryFilter("passport")}
            className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              categoryFilter === "passport"
                ? "bg-emerald-600 text-white shadow-md shadow-emerald-900/40"
                : "bg-emerald-950/30 text-emerald-300 border border-emerald-800/50 hover:bg-emerald-900/40"
            }`}
          >
            <Plane className="w-3.5 h-3.5" />
            <span>✈️ Passports</span>
          </button>

          <button
            onClick={() => setCategoryFilter("expired")}
            className={`px-3.5 py-2 rounded-xl text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 ${
              categoryFilter === "expired"
                ? "bg-rose-600 text-white shadow-md shadow-rose-900/40"
                : "bg-rose-950/30 text-rose-300 border border-rose-800/50 hover:bg-rose-900/40"
            }`}
          >
            <AlertTriangle className="w-3.5 h-3.5" />
            <span>⚠️ Expired ({countExpired})</span>
          </button>
        </div>

        {/* Search & Sort Bar */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-slate-900/70 p-3 rounded-2xl border border-slate-800">
          <div className="relative flex-1 max-w-md">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              placeholder="Search user, email, phone, document, insurance..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="w-full bg-slate-950 border border-slate-800 rounded-xl pl-9 pr-4 py-2 text-xs text-slate-200 placeholder-slate-500 focus:outline-none focus:border-cyan-500"
            />
            {search && (
              <button onClick={() => setSearch("")} className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-500 hover:text-white">
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          <div className="flex items-center gap-2">
            <span className="text-xs text-slate-400 flex items-center gap-1">
              <ArrowUpDown className="w-3.5 h-3.5" />
              Sort:
            </span>
            <select
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value as SortMode)}
              className="bg-slate-950 border border-slate-800 text-slate-300 text-xs rounded-xl px-3 py-1.5 focus:outline-none focus:border-cyan-500 cursor-pointer"
            >
              <option value="daysRemaining">Urgency (Days Remaining)</option>
              <option value="userName">User Name (A-Z)</option>
              <option value="title">Document Title</option>
              <option value="createdAt">Date Created</option>
            </select>
          </div>
        </div>

        {/* Reminders Table / Grid */}
        {filtered.length === 0 ? (
          <div className="p-12 text-center rounded-2xl bg-slate-900/40 border border-slate-800 space-y-3">
            <Bell className="w-10 h-10 text-slate-600 mx-auto" />
            <h3 className="text-sm font-bold text-slate-300">No matching expiry reminders</h3>
            <p className="text-xs text-slate-500 max-w-md mx-auto">
              No user reminders match this search or filter. When users add reminders in the Zenvora mobile app, they automatically sync here in real-time.
            </p>
          </div>
        ) : (
          <div className="space-y-3">
            {filtered.map((r) => {
              const cat = getReminderCategory(r.reminderType, r.documentTitle);
              const Icon = cat.icon;
              const daysColor = getDaysBadgeColor(r.daysRemaining);
              const daysLabel = getDaysLabel(r.daysRemaining);
              const isVehicle = (r.reminderType + " " + r.documentTitle).toLowerCase().includes("insurance") || (r.reminderType + " " + r.documentTitle).toLowerCase().includes("car") || (r.reminderType + " " + r.documentTitle).toLowerCase().includes("bike");

              return (
                <div
                  key={r.reminderId}
                  className="p-4 rounded-2xl bg-slate-950 border border-slate-800/80 hover:border-slate-700 transition-all shadow-sm"
                >
                  <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                    {/* User & Document Metadata */}
                    <div className="flex items-start gap-3.5">
                      <div className={`w-11 h-11 rounded-2xl border flex items-center justify-center shrink-0 ${cat.colorClass}`}>
                        <Icon className="w-5 h-5" />
                      </div>

                      <div className="space-y-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="font-extrabold text-sm text-white tracking-tight">
                            {r.documentTitle}
                          </span>
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${cat.colorClass}`}>
                            {cat.badge}
                          </span>
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${daysColor}`}>
                            {daysLabel}
                          </span>
                        </div>

                        {/* User Details */}
                        <div className="flex items-center gap-3 text-xs text-slate-400 flex-wrap">
                          <span className="text-slate-200 font-semibold flex items-center gap-1">
                            <Users className="w-3.5 h-3.5 text-slate-400" />
                            {r.userName}
                          </span>

                          {r.userEmail && (
                            <span className="text-slate-400 font-mono text-[11px]">
                              {r.userEmail}
                            </span>
                          )}

                          {r.userPhone && (
                            <span className="text-emerald-400 font-mono text-[11px] flex items-center gap-1">
                              <Phone className="w-3 h-3" />
                              {r.userPhone}
                            </span>
                          )}
                        </div>

                        {/* Expiry Details */}
                        <div className="flex items-center gap-3 text-[11px] text-slate-500 pt-0.5">
                          <span className="flex items-center gap-1">
                            <Calendar className="w-3.5 h-3.5 text-slate-400" />
                            Expires: <strong className="text-slate-300 font-mono">{r.expiryDateFormatted}</strong>
                          </span>
                          <span>•</span>
                          <span>UID: <span className="font-mono text-slate-400">{r.uid.slice(0, 8)}...</span></span>
                        </div>
                      </div>
                    </div>

                    {/* Action Buttons */}
                    <div className="flex items-center gap-2 shrink-0 self-end lg:self-center flex-wrap">
                      {/* WhatsApp / Tel direct quick link if phone exists */}
                      {r.userPhone && (
                        <a
                          href={`https://wa.me/91${r.userPhone.replace(/\D/g, "")}?text=${encodeURIComponent(
                            `Hi ${r.userName}, friendly reminder from Zenvora: Your document "${r.documentTitle}" is expiring on ${r.expiryDateFormatted}. Please renew it to stay compliant!`
                          )}`}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="px-3 py-1.5 rounded-xl bg-emerald-950/60 hover:bg-emerald-900/80 text-emerald-300 border border-emerald-700/60 text-xs font-semibold flex items-center gap-1 transition-colors"
                          title="Message on WhatsApp"
                        >
                          <MessageCircle className="w-3.5 h-3.5 text-emerald-400" />
                          <span>WhatsApp</span>
                        </a>
                      )}

                      {/* Partner Deal / Offer Modal Button */}
                      <button
                        onClick={() => openPartnerDealModal(r)}
                        className={`px-3 py-1.5 rounded-xl text-xs font-bold flex items-center gap-1.5 shadow-md transition-all cursor-pointer ${
                          isVehicle
                            ? "bg-gradient-to-r from-blue-600 to-indigo-600 hover:from-blue-500 hover:to-indigo-500 text-white shadow-blue-950"
                            : "bg-slate-800 hover:bg-slate-700 text-amber-300 border border-amber-600/40"
                        }`}
                      >
                        <Gift className="w-3.5 h-3.5" />
                        <span>{isVehicle ? "Offer ACKO Deal" : "Partner Offer"}</span>
                      </button>

                      {/* 1-Click Renewal Nudge */}
                      <button
                        onClick={() => handleNudgeUser(r)}
                        disabled={isSendingNudge === r.reminderId}
                        className="px-3.5 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 font-black text-xs flex items-center gap-1.5 shadow-md shadow-amber-950 transition-colors disabled:opacity-50 cursor-pointer"
                      >
                        <Send className={`w-3.5 h-3.5 ${isSendingNudge === r.reminderId ? "animate-spin" : ""}`} />
                        <span>Nudge</span>
                      </button>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}

        {/* Partner Offer Composer Modal */}
        {partnerModalItem && (
          <div className="fixed inset-0 z-50 bg-black/80 backdrop-blur-sm flex items-center justify-center p-4">
            <div className="w-full max-w-xl bg-slate-900 border border-slate-800 rounded-3xl p-6 shadow-2xl space-y-4 max-h-[90vh] overflow-y-auto">
              <div className="flex items-center justify-between pb-3 border-b border-slate-800">
                <div className="flex items-center gap-2">
                  <div className="w-8 h-8 rounded-xl bg-gradient-to-tr from-blue-600 to-cyan-500 flex items-center justify-center text-white">
                    <Gift className="w-4 h-4" />
                  </div>
                  <div>
                    <h2 className="text-sm font-black text-white">Send Partner Renewal Offer</h2>
                    <p className="text-[11px] text-slate-400">
                      Targeting: <strong className="text-slate-200">{partnerModalItem.userName}</strong> ({partnerModalItem.documentTitle})
                    </p>
                  </div>
                </div>
                <button onClick={() => setPartnerModalItem(null)} className="text-slate-400 hover:text-white p-1">
                  <X className="w-5 h-5" />
                </button>
              </div>

              {/* Preset Selector */}
              <div className="space-y-1.5">
                <label className="text-[11px] font-bold text-slate-300 uppercase tracking-wider">
                  Select Partner Campaign Preset:
                </label>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  {PARTNER_PRESETS.map((p) => (
                    <button
                      key={p.id}
                      type="button"
                      onClick={() => handleSelectPreset(p)}
                      className={`p-2.5 rounded-xl text-left border text-xs transition-all cursor-pointer ${
                        selectedPresetId === p.id
                          ? "bg-blue-950/60 border-blue-500 text-white shadow"
                          : "bg-slate-950 border-slate-800 text-slate-400 hover:border-slate-700"
                      }`}
                    >
                      <div className="font-bold text-slate-200 truncate">{p.name}</div>
                      <div className="text-[10px] text-cyan-400 mt-0.5">{p.tag}</div>
                    </button>
                  ))}
                </div>
              </div>

              {/* Editable Fields */}
              <form onSubmit={handleSendPartnerDeal} className="space-y-3 pt-2">
                <div>
                  <label className="text-xs font-semibold text-slate-300 block mb-1">Notification Title:</label>
                  <input
                    type="text"
                    value={customTitle}
                    onChange={(e) => setCustomTitle(e.target.value)}
                    required
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <div>
                  <label className="text-xs font-semibold text-slate-300 block mb-1">Message Body:</label>
                  <textarea
                    rows={3}
                    value={customBody}
                    onChange={(e) => setCustomBody(e.target.value)}
                    required
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl p-3 text-xs text-white focus:outline-none focus:border-cyan-500"
                  />
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="text-xs font-semibold text-slate-300 block mb-1">CTA Button Text:</label>
                    <input
                      type="text"
                      value={customButton}
                      onChange={(e) => setCustomButton(e.target.value)}
                      required
                      className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-cyan-500"
                    />
                  </div>
                  <div>
                    <label className="text-xs font-semibold text-slate-300 block mb-1">Target Deep-Link / URL:</label>
                    <input
                      type="text"
                      value={customUrl}
                      onChange={(e) => setCustomUrl(e.target.value)}
                      required
                      className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3 py-2 text-xs text-white focus:outline-none focus:border-cyan-500 font-mono text-[11px]"
                    />
                  </div>
                </div>

                {/* Live Preview Box */}
                <div className="p-3 rounded-xl bg-slate-950 border border-slate-800 space-y-1">
                  <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider block">
                    Phone Notification Preview:
                  </span>
                  <div className="text-xs font-bold text-white">{customTitle}</div>
                  <div className="text-[11px] text-slate-300">{customBody}</div>
                  <div className="pt-1">
                    <span className="inline-block px-2.5 py-1 rounded-lg bg-blue-600 text-white text-[10px] font-bold">
                      {customButton}
                    </span>
                  </div>
                </div>

                <div className="flex items-center justify-end gap-2 pt-2">
                  <button
                    type="button"
                    onClick={() => setPartnerModalItem(null)}
                    className="px-4 py-2 rounded-xl text-slate-400 hover:text-white text-xs font-semibold cursor-pointer"
                  >
                    Cancel
                  </button>
                  <Button
                    type="submit"
                    disabled={isSendingPartnerDeal}
                    className="flex items-center gap-1.5"
                  >
                    <Send className={`w-3.5 h-3.5 ${isSendingPartnerDeal ? "animate-spin" : ""}`} />
                    <span>{isSendingPartnerDeal ? "Sending Offer..." : "Send Partner Offer"}</span>
                  </Button>
                </div>
              </form>
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
}
