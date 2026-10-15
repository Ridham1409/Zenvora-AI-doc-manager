"use client";

import React, { useState, useEffect, useCallback } from "react";
import { DashboardLayout } from "../../components/layout/DashboardLayout";
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from "../../components/ui/Card";
import { MetricCard } from "../../components/ui/MetricCard";
import { Button } from "../../components/ui/Button";
import { StateView } from "../../components/ui/StateView";
import { Badge } from "../../components/ui/Badge";
import {
  BarChart3,
  Users,
  UserPlus,
  Clock,
  Activity,
  Calendar,
  RefreshCw,
  ExternalLink,
  AlertCircle,
  Eye,
} from "lucide-react";
import { CONSOLE_DEEP_LINKS } from "../../lib/firebase/config";
import { useAuth } from "../../lib/auth/auth-context";

interface AnalyticsData {
  status: "not_connected" | "mock_preview" | "connected";
  message?: string;
  propertyId?: string;
  metrics?: {
    activeUsers30d: number;
    newUsers30d: number;
    sessions30d: number;
    avgSessionDurationSec: number;
    events: { name: string; count: number }[];
  };
}

export default function AnalyticsPage() {
  const { getIdToken } = useAuth();
  const [loading, setLoading] = useState(true);
  const [data, setData] = useState<AnalyticsData | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [previewMode, setPreviewMode] = useState(false);
  const [dateRange, setDateRange] = useState("30d");

  const fetchAnalytics = useCallback(async (usePreview = previewMode) => {
    setLoading(true);
    setError(null);
    try {
      const token = await getIdToken();
      const query = usePreview ? "?mock=true" : "";
      const res = await fetch(`/api/analytics${query}`, {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      const result = await res.json();
      if (res.ok && result.success) {
        setData(result.data);
      } else {
        setError(result.error || "Failed to load Google Analytics data.");
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Network error");
    } finally {
      setLoading(false);
    }
  }, [getIdToken, previewMode]);

  useEffect(() => {
    fetchAnalytics(previewMode);
  }, [previewMode, fetchAnalytics]);

  const togglePreview = () => {
    const next = !previewMode;
    setPreviewMode(next);
  };

  return (
    <DashboardLayout
      title="Google Analytics (GA4)"
      subtitle="Audience engagement, user retention, and application telemetry"
      actions={
        <div className="flex items-center gap-2">
          {process.env.NODE_ENV !== "production" && (
            <Button
              size="sm"
              variant={previewMode ? "secondary" : "outline"}
              onClick={togglePreview}
              icon={<Eye className="w-3.5 h-3.5" />}
              className="text-xs"
            >
              {previewMode ? "Exit Preview" : "Preview Mock Data"}
            </Button>
          )}
          <Button
            size="sm"
            variant="outline"
            onClick={() => fetchAnalytics()}
            loading={loading}
            icon={<RefreshCw className="w-3.5 h-3.5" />}
          >
            Refresh
          </Button>
        </div>
      }
    >
      {/* Date Range & Controls */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 bg-slate-900/60 border border-slate-800 p-3 rounded-xl">
        <div className="flex items-center gap-2">
          <Calendar className="w-4 h-4 text-zenvora-cyan" />
          <span className="text-xs font-medium text-slate-300">Reporting Range:</span>
          <div className="flex rounded-lg bg-slate-950 p-0.5 border border-slate-800">
            {["7d", "30d", "90d"].map((r) => (
              <button
                key={r}
                onClick={() => setDateRange(r)}
                className={`px-2.5 py-1 text-xs rounded-md font-medium transition-colors ${
                  dateRange === r
                    ? "bg-zenvora-600 text-white"
                    : "text-slate-400 hover:text-slate-200"
                }`}
              >
                Last {r.replace("d", " Days")}
              </button>
            ))}
          </div>
        </div>

        <a
          href={CONSOLE_DEEP_LINKS.analytics}
          target="_blank"
          rel="noopener noreferrer"
          className="inline-flex items-center gap-1.5 text-xs text-zenvora-cyan hover:underline font-medium"
        >
          <span>Open Google Analytics Console</span>
          <ExternalLink className="w-3 h-3" />
        </a>
      </div>

      {/* Preview Mode Disclaimer Banner */}
      {previewMode && (
        <div className="bg-amber-500/10 border border-amber-500/20 rounded-xl p-3 flex items-center justify-between text-xs text-amber-300">
          <div className="flex items-center gap-2">
            <AlertCircle className="w-4 h-4 text-amber-400 shrink-0" />
            <span>
              <strong>Development Mock Preview Active:</strong> Displaying simulated telemetry for UI verification.
              Actual production analytics require setting <code className="font-mono bg-slate-900 px-1 py-0.5 rounded text-amber-200">GA4_PROPERTY_ID</code>.
            </span>
          </div>
          <button onClick={() => setPreviewMode(false)} className="text-xs underline hover:text-white">
            Dismiss
          </button>
        </div>
      )}

      {loading ? (
        <StateView state="loading" title="Querying Google Analytics Data API..." />
      ) : error ? (
        <StateView state="error" errorDetail={error} onRetry={() => fetchAnalytics()} />
      ) : data?.status === "not_connected" ? (
        <StateView
          state="not_connected"
          title="Google Analytics 4 Not Connected"
          description="Direct reporting via the Google Analytics Data API requires configuring your GA4 Property ID and server service account."
          missingKeys={["GA4_PROPERTY_ID"]}
          consoleLink={CONSOLE_DEEP_LINKS.analytics}
          consoleLabel="Find Property ID in Analytics Console"
          onRetry={() => fetchAnalytics()}
        />
      ) : data?.metrics ? (
        <div className="space-y-6">
          {/* Key Metrics */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <MetricCard
              title="Active Users (30d)"
              value={data.metrics.activeUsers30d.toLocaleString()}
              subtitle="Unique mobile devices"
              badgeText="Active"
              badgeVariant="connected"
              icon={<Users className="w-5 h-5 text-blue-400" />}
              trend={{ value: "14.2%", isPositive: true }}
            />
            <MetricCard
              title="New Users"
              value={data.metrics.newUsers30d.toLocaleString()}
              subtitle="First opens in 30 days"
              badgeText="Acquisition"
              badgeVariant="info"
              icon={<UserPlus className="w-5 h-5 text-cyan-400" />}
              trend={{ value: "8.6%", isPositive: true }}
            />
            <MetricCard
              title="Total Sessions"
              value={data.metrics.sessions30d.toLocaleString()}
              subtitle="App foreground sessions"
              badgeText="Engagement"
              badgeVariant="connected"
              icon={<Activity className="w-5 h-5 text-indigo-400" />}
            />
            <MetricCard
              title="Avg Session Duration"
              value={`${Math.floor(data.metrics.avgSessionDurationSec / 60)}m ${data.metrics.avgSessionDurationSec % 60}s`}
              subtitle="Time per active session"
              badgeText="Retention"
              badgeVariant="info"
              icon={<Clock className="w-5 h-5 text-emerald-400" />}
            />
          </div>

          {/* Top Custom Events Table */}
          <Card glass>
            <CardHeader>
              <div>
                <CardTitle className="flex items-center gap-2">
                  <BarChart3 className="w-4 h-4 text-zenvora-cyan" />
                  Key Feature Engagement Events
                </CardTitle>
                <CardDescription>
                  Aggregated app events tracking scanner usage, PDF export, and security actions.
                </CardDescription>
              </div>
              <Badge variant="neutral" dot={false}>Privacy Preserved</Badge>
            </CardHeader>
            <CardContent>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-950/60 border-b border-slate-800 text-slate-400 font-medium uppercase tracking-wider">
                    <tr>
                      <th className="py-3 px-4">Event Name</th>
                      <th className="py-3 px-4">Description</th>
                      <th className="py-3 px-4 text-right">Count (30d)</th>
                      <th className="py-3 px-4 text-right">Trend</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {data.metrics.events.map((evt) => (
                      <tr key={evt.name} className="hover:bg-slate-800/40 transition-colors">
                        <td className="py-3 px-4 font-mono text-zenvora-cyan font-medium">
                          {evt.name}
                        </td>
                        <td className="py-3 px-4 text-slate-300">
                          {evt.name === "document_scanned" && "Smart Auto/Manual scan completed"}
                          {evt.name === "pdf_exported" && "PDF generated & exported"}
                          {evt.name === "ocr_completed" && "On-device OCR extracted locally"}
                          {evt.name === "folder_created" && "Category or folder organized"}
                          {evt.name === "app_lock_enabled" && "Biometric app lock configured"}
                        </td>
                        <td className="py-3 px-4 text-right font-semibold text-slate-100">
                          {evt.count.toLocaleString()}
                        </td>
                        <td className="py-3 px-4 text-right text-emerald-400 font-medium">
                          ↑ 12%
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </CardContent>
          </Card>
        </div>
      ) : (
        <StateView state="empty" title="No Analytics Data Found" onRetry={() => fetchAnalytics()} />
      )}
    </DashboardLayout>
  );
}
