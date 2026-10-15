"use client";

import React, { useState, useEffect, useCallback } from "react";
import { DashboardLayout } from "../../components/layout/DashboardLayout";
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from "../../components/ui/Card";
import { MetricCard } from "../../components/ui/MetricCard";
import { Button } from "../../components/ui/Button";
import { StateView } from "../../components/ui/StateView";
import { Badge } from "../../components/ui/Badge";
import {
  DollarSign,
  TrendingUp,
  Eye,
  MousePointer,
  RefreshCw,
  ExternalLink,
  AlertCircle,
  HelpCircle,
  CheckCircle2,
  Lock,
} from "lucide-react";
import { CONSOLE_DEEP_LINKS } from "../../lib/firebase/config";
import { useAuth } from "../../lib/auth/auth-context";

interface AdMobData {
  status: "not_connected" | "mock_preview" | "connected";
  message?: string;
  publisherId?: string;
  missingKeys?: string[];
  metrics?: {
    estimatedEarningsToday: string;
    estimatedEarningsYesterday: string;
    estimatedEarningsLast7Days: string;
    finalizedEarningsLastMonth: string;
    impressions30d: number;
    clicks30d: number;
    ctr: string;
    ecpm: string;
  };
}

export default function AdMobPage() {
  const { getIdToken } = useAuth();
  const [loading, setLoading] = useState(true);
  const [data, setData] = useState<AdMobData | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [previewMode, setPreviewMode] = useState(false);

  const fetchAdMob = useCallback(async (usePreview = previewMode) => {
    setLoading(true);
    setError(null);
    try {
      const token = await getIdToken();
      const query = usePreview ? "?mock=true" : "";
      const res = await fetch(`/api/admob${query}`, {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      const result = await res.json();
      if (res.ok && result.success) {
        setData(result.data);
      } else {
        setError(result.error || "Failed to load AdMob metrics.");
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Network error");
    } finally {
      setLoading(false);
    }
  }, [getIdToken, previewMode]);

  useEffect(() => {
    fetchAdMob(previewMode);
  }, [previewMode, fetchAdMob]);

  const togglePreview = () => {
    const next = !previewMode;
    setPreviewMode(next);
  };

  return (
    <DashboardLayout
      title="Google AdMob Reports"
      subtitle="Monetization analytics, ad impressions, and official publisher revenue"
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
              {previewMode ? "Exit Preview" : "Preview Mock Layout"}
            </Button>
          )}
          <Button
            size="sm"
            variant="outline"
            onClick={() => fetchAdMob()}
            loading={loading}
            icon={<RefreshCw className="w-3.5 h-3.5" />}
          >
            Refresh
          </Button>
        </div>
      }
    >
      {/* AdMob Official Portal Link Banner */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 bg-slate-900/60 border border-slate-800 p-4 rounded-xl">
        <div className="flex items-center gap-3">
          <div className="p-2 rounded-lg bg-emerald-500/10 border border-emerald-500/20 text-emerald-400">
            <DollarSign className="w-5 h-5" />
          </div>
          <div>
            <h4 className="text-sm font-semibold text-slate-100">Official Google AdMob Portal</h4>
            <p className="text-xs text-slate-400">
              For real-time ad unit mediation, live payments, and ad policy compliance.
            </p>
          </div>
        </div>
        <a
          href={CONSOLE_DEEP_LINKS.admob}
          target="_blank"
          rel="noopener noreferrer"
          className="inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs font-medium text-emerald-300 hover:text-white bg-slate-800 rounded-lg border border-slate-700 transition-colors shrink-0"
        >
          <span>Open AdMob Console</span>
          <ExternalLink className="w-3.5 h-3.5" />
        </a>
      </div>

      {/* Preview Mode Disclaimer Banner */}
      {previewMode && (
        <div className="bg-amber-500/10 border border-amber-500/20 rounded-xl p-3 flex items-center justify-between text-xs text-amber-300">
          <div className="flex items-center gap-2">
            <AlertCircle className="w-4 h-4 text-amber-400 shrink-0" />
            <span>
              <strong>Development Mock Preview Active:</strong> Displaying simulated revenue structure for UI layout validation.
              Real monetization data requires completing the Step 4 AdMob OAuth integration.
            </span>
          </div>
          <button onClick={() => setPreviewMode(false)} className="text-xs underline hover:text-white">
            Dismiss
          </button>
        </div>
      )}

      {loading ? (
        <StateView state="loading" title="Contacting Google AdMob Reporting API..." />
      ) : error ? (
        <StateView state="error" errorDetail={error} onRetry={() => fetchAdMob()} />
      ) : data?.status === "not_connected" ? (
        <div className="space-y-6">
          <StateView
            state="not_connected"
            title="Google AdMob API Not Connected"
            description="The AdMob module requires server-side OAuth 2.0 refresh credentials to query publisher earnings securely."
            missingKeys={data.missingKeys || ["ADMOB_PUBLISHER_ID", "ADMOB_CLIENT_ID", "ADMOB_CLIENT_SECRET", "ADMOB_REFRESH_TOKEN"]}
            consoleLink={CONSOLE_DEEP_LINKS.admob}
            consoleLabel="Open AdMob Portal"
            onRetry={() => fetchAdMob()}
          />

          {/* OAuth Setup Roadmap Card */}
          <Card glass>
            <CardHeader>
              <div>
                <CardTitle className="text-sm flex items-center gap-2">
                  <Lock className="w-4 h-4 text-zenvora-cyan" />
                  Step 4 OAuth Implementation Roadmap
                </CardTitle>
                <CardDescription>Secure token architecture requirements for production AdMob reporting.</CardDescription>
              </div>
            </CardHeader>
            <CardContent className="space-y-4 text-xs">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div className="p-3.5 rounded-lg bg-slate-950/60 border border-slate-800 space-y-1.5">
                  <span className="font-semibold text-slate-200">1. Google Cloud OAuth Consent</span>
                  <p className="text-slate-400 leading-relaxed">
                    Create an internal OAuth 2.0 client ID with scope <code className="text-cyan-300">https://www.googleapis.com/auth/admob.readonly</code>.
                  </p>
                </div>
                <div className="p-3.5 rounded-lg bg-slate-950/60 border border-slate-800 space-y-1.5">
                  <span className="font-semibold text-slate-200">2. Server-Only Refresh Token</span>
                  <p className="text-slate-400 leading-relaxed">
                    Store refresh token in server environment. The client browser NEVER interacts with or receives the raw OAuth token.
                  </p>
                </div>
                <div className="p-3.5 rounded-lg bg-slate-950/60 border border-slate-800 space-y-1.5">
                  <span className="font-semibold text-slate-200">3. Estimated vs Finalized Revenue</span>
                  <p className="text-slate-400 leading-relaxed">
                    Clear separation prevents discrepancies between unverified intra-day estimates and audited monthly payouts.
                  </p>
                </div>
                <div className="p-3.5 rounded-lg bg-slate-950/60 border border-slate-800 space-y-1.5">
                  <span className="font-semibold text-slate-200">4. Safe Caching</span>
                  <p className="text-slate-400 leading-relaxed">
                    Cache aggregate metrics server-side (60-minute TTL) to stay within Google AdMob API quota limits.
                  </p>
                </div>
              </div>
            </CardContent>
          </Card>
        </div>
      ) : data?.metrics ? (
        <div className="space-y-6">
          {/* Revenue Separation: Estimated vs Finalized */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <Card glass className="border-emerald-500/30">
              <CardHeader className="pb-3">
                <CardTitle className="text-xs uppercase tracking-wider text-emerald-400 flex items-center gap-2">
                  <TrendingUp className="w-4 h-4" />
                  Estimated Earnings (Unverified)
                </CardTitle>
                <Badge variant="connected" dot={false} className="text-[10px]">Intra-Day</Badge>
              </CardHeader>
              <CardContent className="grid grid-cols-3 gap-3 pt-0">
                <div className="bg-slate-950/60 p-3 rounded-lg border border-slate-800">
                  <span className="text-[11px] text-slate-400 block">Today</span>
                  <span className="text-lg font-bold text-slate-100 mt-1 block">
                    {data.metrics.estimatedEarningsToday}
                  </span>
                </div>
                <div className="bg-slate-950/60 p-3 rounded-lg border border-slate-800">
                  <span className="text-[11px] text-slate-400 block">Yesterday</span>
                  <span className="text-lg font-bold text-slate-100 mt-1 block">
                    {data.metrics.estimatedEarningsYesterday}
                  </span>
                </div>
                <div className="bg-slate-950/60 p-3 rounded-lg border border-slate-800">
                  <span className="text-[11px] text-slate-400 block">Last 7 Days</span>
                  <span className="text-lg font-bold text-emerald-400 mt-1 block">
                    {data.metrics.estimatedEarningsLast7Days}
                  </span>
                </div>
              </CardContent>
            </Card>

            <Card glass className="border-blue-500/30">
              <CardHeader className="pb-3">
                <CardTitle className="text-xs uppercase tracking-wider text-cyan-400 flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4" />
                  Finalized Payouts (Audited)
                </CardTitle>
                <Badge variant="info" dot={false} className="text-[10px]">Settled</Badge>
              </CardHeader>
              <CardContent className="flex items-center justify-between pt-0">
                <div>
                  <span className="text-xs text-slate-400 block">Last Month Settled Revenue</span>
                  <span className="text-2xl font-bold text-slate-100 mt-1 block">
                    {data.metrics.finalizedEarningsLastMonth}
                  </span>
                  <span className="text-[11px] text-slate-400 mt-1 block">
                    Audited and approved by Google AdSense/AdMob
                  </span>
                </div>
                <div className="p-3 rounded-xl bg-slate-950 border border-slate-800 text-center">
                  <span className="text-[10px] text-slate-400 block uppercase">Payment Status</span>
                  <span className="text-xs font-semibold text-emerald-400 mt-0.5 block">Approved</span>
                </div>
              </CardContent>
            </Card>
          </div>

          {/* Ad Unit Impressions & Engagement */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <MetricCard
              title="Ad Impressions (30d)"
              value={data.metrics.impressions30d.toLocaleString()}
              subtitle="Rendered banner & interstitial ads"
              badgeText="Volume"
              badgeVariant="info"
              icon={<Eye className="w-5 h-5 text-blue-400" />}
            />
            <MetricCard
              title="Ad Clicks"
              value={data.metrics.clicks30d.toLocaleString()}
              subtitle="User click-throughs"
              badgeText="Interactions"
              badgeVariant="connected"
              icon={<MousePointer className="w-5 h-5 text-emerald-400" />}
            />
            <MetricCard
              title="Click-Through Rate (CTR)"
              value={data.metrics.ctr}
              subtitle="Clicks per impression"
              badgeText="Efficiency"
              badgeVariant="info"
              icon={<TrendingUp className="w-5 h-5 text-cyan-400" />}
            />
            <MetricCard
              title="Average eCPM"
              value={data.metrics.ecpm}
              subtitle="Revenue per 1,000 impressions"
              badgeText="Yield"
              badgeVariant="connected"
              icon={<DollarSign className="w-5 h-5 text-amber-400" />}
            />
          </div>
        </div>
      ) : (
        <StateView state="empty" title="No AdMob Data Available" onRetry={() => fetchAdMob()} />
      )}
    </DashboardLayout>
  );
}
