"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { DashboardLayout } from "../components/layout/DashboardLayout";
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from "../components/ui/Card";
import { MetricCard } from "../components/ui/MetricCard";
import { Badge } from "../components/ui/Badge";
import { Button } from "../components/ui/Button";
import { StateView } from "../components/ui/StateView";
import {
  BarChart3,
  Flame,
  Zap,
  DollarSign,
  ShieldCheck,
  ExternalLink,
  RefreshCw,
  ArrowRight,
  Lock,
  Layers,
  Server,
  AlertTriangle,
  Users,
} from "lucide-react";
import { CONSOLE_DEEP_LINKS } from "../lib/firebase/config";
import { SystemServiceStatus } from "../lib/auth/types";
import { useAuth } from "../lib/auth/auth-context";

export default function OverviewPage() {
  const { getIdToken } = useAuth();
  const [loading, setLoading] = useState(true);
  const [services, setServices] = useState<SystemServiceStatus[]>([]);
  const [error, setError] = useState<string | null>(null);

  const fetchStatus = async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getIdToken();
      const res = await fetch("/api/system/status", {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      const data = await res.json();
      if (res.ok && data.success) {
        setServices(data.data.services || []);
      } else {
        setError(data.error || "Failed to fetch system service status.");
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Network error");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchStatus();
  }, []);

  return (
    <DashboardLayout
      title="System Overview"
      subtitle="Operational telemetry and service integration status for Zenvora"
      actions={
        <Button
          size="sm"
          variant="outline"
          onClick={fetchStatus}
          loading={loading}
          icon={<RefreshCw className="w-3.5 h-3.5" />}
        >
          Refresh Status
        </Button>
      }
    >
      {/* Privacy Banner */}
      <div className="bg-gradient-to-r from-blue-950/40 via-slate-900 to-slate-950 border border-zenvora-500/30 rounded-2xl p-4 sm:p-5 flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5">
          <div className="w-10 h-10 rounded-xl bg-zenvora-600/20 border border-zenvora-cyan/40 flex items-center justify-center text-zenvora-cyan shrink-0 mt-0.5">
            <Lock className="w-5 h-5" />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h3 className="text-sm font-semibold text-white">Local-First Document Privacy Guarantee</h3>
              <Badge variant="connected" dot>Enforced</Badge>
            </div>
            <p className="text-xs text-slate-400 mt-1 leading-relaxed max-w-2xl">
              Zenvora processes all document scanning, on-device OCR, compression, and PDF editing locally on the user&apos;s device.
              This dashboard only monitors aggregated operational telemetry, crash diagnostics, and ad performance.
            </p>
          </div>
        </div>
        <Link href="/security">
          <Button size="sm" variant="secondary" className="text-xs shrink-0 whitespace-nowrap">
            View Privacy Audit
          </Button>
        </Link>
      </div>

      {/* Users & Telemetry Quick Banner */}
      <div className="bg-gradient-to-r from-indigo-950/40 via-slate-900 to-slate-950 border border-indigo-500/30 rounded-2xl p-4 sm:p-5 flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5">
          <div className="w-10 h-10 rounded-xl bg-indigo-600/20 border border-indigo-500/40 flex items-center justify-center text-indigo-400 shrink-0 mt-0.5">
            <Users className="w-5 h-5" />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h3 className="text-sm font-semibold text-white">Firestore User Directory & Live Telemetry</h3>
              <Badge variant="connected" dot>Live Sync</Badge>
            </div>
            <p className="text-xs text-slate-400 mt-1 leading-relaxed max-w-2xl">
              Track real-time registered users, on-device document totals, scans, OCR success, and ad impression metrics directly from Firebase Cloud Firestore.
            </p>
          </div>
        </div>
        <Link href="/users">
          <Button size="sm" variant="primary" className="text-xs shrink-0 whitespace-nowrap bg-indigo-600 hover:bg-indigo-500 text-white">
            Open User Directory
          </Button>
        </Link>
      </div>

      {/* Primary KPI Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <MetricCard
          title="Crash-Free Benchmark"
          value="> 99.5%"
          subtitle="Target stability SLA"
          badgeText="SLA Baseline"
          badgeVariant="connected"
          icon={<Flame className="w-5 h-5 text-amber-400" />}
        />
        <MetricCard
          title="App Cold Start SLA"
          value="< 800ms"
          subtitle="Target launch metric"
          badgeText="Performance"
          badgeVariant="info"
          icon={<Zap className="w-5 h-5 text-cyan-400" />}
        />
        <MetricCard
          title="Active Devices"
          value="Pending API"
          subtitle="GA4 Property telemetry"
          badgeText="Telemetry"
          badgeVariant="not_connected"
          icon={<BarChart3 className="w-5 h-5 text-blue-400" />}
        />
        <MetricCard
          title="Monetization"
          value="OAuth Flow"
          subtitle="AdMob Publisher API"
          badgeText="Revenue"
          badgeVariant="not_connected"
          icon={<DollarSign className="w-5 h-5 text-emerald-400" />}
        />
      </div>

      {/* Integration Status Grid */}
      <Card glass>
        <CardHeader>
          <div>
            <CardTitle className="flex items-center gap-2">
              <Server className="w-4 h-4 text-zenvora-cyan" />
              Service Integration Health
            </CardTitle>
            <CardDescription>
              Status of all Google Cloud, Firebase, and AdMob data connections.
            </CardDescription>
          </div>
          <Badge variant="neutral" dot={false}>5 Subsystems</Badge>
        </CardHeader>
        <CardContent>
          {loading ? (
            <StateView state="loading" title="Auditing service connections..." />
          ) : error ? (
            <StateView state="error" errorDetail={error} onRetry={fetchStatus} />
          ) : (
            <div className="space-y-3.5">
              {services.map((svc) => (
                <div
                  key={svc.id}
                  className="flex flex-col md:flex-row items-start md:items-center justify-between p-4 rounded-xl bg-slate-950/60 border border-slate-800/80 hover:border-slate-700/80 transition-all gap-4"
                >
                  <div className="space-y-1">
                    <div className="flex items-center gap-2.5">
                      <span className="text-sm font-semibold text-slate-100">{svc.name}</span>
                      <Badge
                        variant={svc.status === "connected" ? "connected" : "not_connected"}
                        dot
                      >
                        {svc.statusText}
                      </Badge>
                    </div>
                    <p className="text-xs text-slate-400 max-w-xl">{svc.description}</p>
                    {svc.missingEnvKeys.length > 0 && (
                      <div className="flex items-center gap-2 text-[11px] text-amber-400 font-mono pt-1">
                        <AlertTriangle className="w-3.5 h-3.5" />
                        <span>Missing env: {svc.missingEnvKeys.join(", ")}</span>
                      </div>
                    )}
                  </div>

                  <div className="flex items-center gap-2 shrink-0 w-full md:w-auto justify-end">
                    {svc.deepLink && (
                      <a
                        href={svc.deepLink}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium text-slate-300 hover:text-white bg-slate-800/80 hover:bg-slate-800 rounded-lg border border-slate-700 transition-colors"
                      >
                        <span>Console</span>
                        <ExternalLink className="w-3 h-3 text-slate-400" />
                      </a>
                    )}
                    {svc.id === "google-analytics" && (
                      <Link href="/analytics">
                        <Button size="sm" variant="outline" className="text-xs">
                          Open Analytics
                        </Button>
                      </Link>
                    )}
                    {svc.id === "crashlytics" && (
                      <Link href="/crashlytics">
                        <Button size="sm" variant="outline" className="text-xs">
                          Crashlytics
                        </Button>
                      </Link>
                    )}
                    {svc.id === "performance" && (
                      <Link href="/performance">
                        <Button size="sm" variant="outline" className="text-xs">
                          Performance
                        </Button>
                      </Link>
                    )}
                    {svc.id === "admob" && (
                      <Link href="/admob">
                        <Button size="sm" variant="outline" className="text-xs">
                          AdMob
                        </Button>
                      </Link>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      {/* Quick Launchpad */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <Link href="/analytics" className="group">
          <Card glass className="p-5 hover:border-zenvora-500/50 transition-all cursor-pointer h-full">
            <div className="flex items-center justify-between">
              <div className="p-2.5 rounded-lg bg-blue-500/10 border border-blue-500/20 text-blue-400">
                <BarChart3 className="w-5 h-5" />
              </div>
              <ArrowRight className="w-4 h-4 text-slate-500 group-hover:text-zenvora-cyan transition-colors" />
            </div>
            <h4 className="text-sm font-semibold text-slate-100 mt-3">Google Analytics 4</h4>
            <p className="text-xs text-slate-400 mt-1">
              Configure GA4 Data API for aggregate user growth and scan activity metrics.
            </p>
          </Card>
        </Link>

        <Link href="/crashlytics" className="group">
          <Card glass className="p-5 hover:border-zenvora-500/50 transition-all cursor-pointer h-full">
            <div className="flex items-center justify-between">
              <div className="p-2.5 rounded-lg bg-amber-500/10 border border-amber-500/20 text-amber-400">
                <Flame className="w-5 h-5" />
              </div>
              <ArrowRight className="w-4 h-4 text-slate-500 group-hover:text-zenvora-cyan transition-colors" />
            </div>
            <h4 className="text-sm font-semibold text-slate-100 mt-3">Crash Diagnostics</h4>
            <p className="text-xs text-slate-400 mt-1">
              Direct access to live Crashlytics reports, fatal exceptions, and ANR telemetry.
            </p>
          </Card>
        </Link>

        <Link href="/admob" className="group">
          <Card glass className="p-5 hover:border-zenvora-500/50 transition-all cursor-pointer h-full">
            <div className="flex items-center justify-between">
              <div className="p-2.5 rounded-lg bg-emerald-500/10 border border-emerald-500/20 text-emerald-400">
                <DollarSign className="w-5 h-5" />
              </div>
              <ArrowRight className="w-4 h-4 text-slate-500 group-hover:text-zenvora-cyan transition-colors" />
            </div>
            <h4 className="text-sm font-semibold text-slate-100 mt-3">Monetization & AdMob</h4>
            <p className="text-xs text-slate-400 mt-1">
              Track estimated earnings, impressions, eCPM, and publisher reports via OAuth.
            </p>
          </Card>
        </Link>
      </div>
    </DashboardLayout>
  );
}
