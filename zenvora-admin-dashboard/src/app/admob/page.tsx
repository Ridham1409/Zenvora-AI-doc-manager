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
  ShieldCheck,
  ShieldOff,
  Sliders,
  Tv,
  Monitor,
  Smartphone,
  Layers,
  Save,
} from "lucide-react";
import { CONSOLE_DEEP_LINKS } from "../../lib/firebase/config";
import { useAuth } from "../../lib/auth/auth-context";

type AdMode =
  | "all"
  | "disabled"
  | "banner_only"
  | "video_only"
  | "app_open_only"
  | "custom";

interface GlobalAdControlConfig {
  adsEnabled: boolean;
  adMode: AdMode;
  bannerEnabled: boolean;
  interstitialEnabled: boolean;
  rewardedEnabled: boolean;
  appOpenEnabled: boolean;
  nativeEnabled: boolean;
  folderExitAdsEnabled?: boolean;
  checklistItemAdsEnabled?: boolean;
  folderCreateAdsEnabled?: boolean;
  documentImportAdsEnabled?: boolean;
  updatedAt?: number;
  updatedBy?: string;
}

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
  const [previewMode, setPreviewMode] = useState(true); // Default to preview mode so user sees metrics + remote controls immediately

  // Remote Live Ad Control State
  const [adConfig, setAdConfig] = useState<GlobalAdControlConfig>({
    adsEnabled: true,
    adMode: "all",
    bannerEnabled: true,
    interstitialEnabled: true,
    rewardedEnabled: true,
    appOpenEnabled: true,
    nativeEnabled: true,
    folderExitAdsEnabled: false,
    checklistItemAdsEnabled: false,
    folderCreateAdsEnabled: true,
    documentImportAdsEnabled: true,
  });
  const [configLoading, setConfigLoading] = useState(true);
  const [configSaving, setConfigSaving] = useState(false);
  const [configFeedback, setConfigFeedback] = useState<{ type: "success" | "error"; text: string } | null>(null);

  const fetchAdConfig = useCallback(async () => {
    setConfigLoading(true);
    try {
      const token = await getIdToken();
      const res = await fetch("/api/admob/config", {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      const json = await res.json();
      if (res.ok && json.success && json.config) {
        setAdConfig(json.config);
      }
    } catch {
      // Keep default state on offline preview
    } finally {
      setConfigLoading(false);
    }
  }, [getIdToken]);

  const applyAdConfig = useCallback(
    async (nextConfig: GlobalAdControlConfig, statusMessage?: string) => {
      setConfigSaving(true);
      setConfigFeedback(null);
      try {
        const token = await getIdToken();
        const res = await fetch("/api/admob/config", {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            ...(token ? { Authorization: `Bearer ${token}` } : {}),
          },
          body: JSON.stringify(nextConfig),
        });
        const json = await res.json();
        if (res.ok && json.success && json.config) {
          setAdConfig(json.config);
          setConfigFeedback({
            type: "success",
            text: statusMessage || "Live Ad controls updated across all Zenvora users!",
          });
        } else {
          setConfigFeedback({
            type: "error",
            text: json.error || "Failed to update live ad settings.",
          });
        }
      } catch (err: unknown) {
        setConfigFeedback({
          type: "error",
          text: err instanceof Error ? err.message : "Network error while saving ad controls",
        });
      } finally {
        setConfigSaving(false);
      }
    },
    [getIdToken]
  );

  const selectPresetMode = (mode: AdMode) => {
    const presetMap: Record<AdMode, GlobalAdControlConfig> = {
      all: {
        adsEnabled: true,
        adMode: "all",
        bannerEnabled: true,
        interstitialEnabled: true,
        rewardedEnabled: true,
        appOpenEnabled: true,
        nativeEnabled: true,
      },
      disabled: {
        adsEnabled: false,
        adMode: "disabled",
        bannerEnabled: false,
        interstitialEnabled: false,
        rewardedEnabled: false,
        appOpenEnabled: false,
        nativeEnabled: false,
      },
      banner_only: {
        adsEnabled: true,
        adMode: "banner_only",
        bannerEnabled: true,
        interstitialEnabled: false,
        rewardedEnabled: false,
        appOpenEnabled: false,
        nativeEnabled: false,
      },
      video_only: {
        adsEnabled: true,
        adMode: "video_only",
        bannerEnabled: false,
        interstitialEnabled: true,
        rewardedEnabled: true,
        appOpenEnabled: false,
        nativeEnabled: false,
      },
      app_open_only: {
        adsEnabled: true,
        adMode: "app_open_only",
        bannerEnabled: false,
        interstitialEnabled: false,
        rewardedEnabled: false,
        appOpenEnabled: true,
        nativeEnabled: false,
      },
      custom: {
        ...adConfig,
        adMode: "custom",
      },
    };
    const next = presetMap[mode];
    setAdConfig(next);
    applyAdConfig(
      next,
      mode === "disabled"
        ? "Ads closed for ALL users immediately!"
        : `Switched all users to '${mode.replace("_", " ")}' ad mode!`
    );
  };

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

  useEffect(() => {
    fetchAdConfig();
  }, [fetchAdConfig]);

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
          <Button
            size="sm"
            variant={previewMode ? "secondary" : "outline"}
            onClick={togglePreview}
            icon={<Eye className="w-3.5 h-3.5" />}
            className="text-xs"
          >
            {previewMode ? "Exit Preview" : "Preview Mock Layout"}
          </Button>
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

      {/* Live Remote Ad Control Center (All Users) */}
      <Card glass className="border-cyan-500/30">
        <CardHeader className="pb-3">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 w-full">
            <div>
              <CardTitle className="text-sm flex items-center gap-2 text-slate-100">
                <Sliders className="w-4 h-4 text-cyan-400" />
                Live Remote Ad Controls (All Users)
              </CardTitle>
              <CardDescription>
                Instantly close ads for all users, run only Banners, only Video ads, or only App Open ads via Firestore live sync.
              </CardDescription>
            </div>
            <div className="flex items-center gap-2">
              <Badge
                variant={adConfig.adsEnabled ? "connected" : "warning"}
                dot={true}
                className="text-[11px]"
              >
                {adConfig.adsEnabled
                  ? `Active: ${adConfig.adMode.replace("_", " ").toUpperCase()}`
                  : "ADS CLOSED FOR ALL USERS"}
              </Badge>
            </div>
          </div>
        </CardHeader>
        <CardContent className="space-y-4">
          {/* Quick Preset Modes */}
          <div className="flex flex-wrap gap-2">
            <Button
              size="sm"
              variant={!adConfig.adsEnabled || adConfig.adMode === "disabled" ? "primary" : "outline"}
              disabled={configLoading || configSaving}
              onClick={() => selectPresetMode("disabled")}
              icon={<ShieldOff className="w-3.5 h-3.5" />}
              className={!adConfig.adsEnabled ? "bg-rose-600 hover:bg-rose-500 text-white border-rose-500" : ""}
            >
              Close Ads for All Users
            </Button>
            <Button
              size="sm"
              variant={adConfig.adsEnabled && adConfig.adMode === "all" ? "primary" : "outline"}
              disabled={configLoading || configSaving}
              onClick={() => selectPresetMode("all")}
              icon={<ShieldCheck className="w-3.5 h-3.5" />}
            >
              All Ads Active
            </Button>
            <Button
              size="sm"
              variant={adConfig.adsEnabled && adConfig.adMode === "banner_only" ? "primary" : "outline"}
              disabled={configLoading || configSaving}
              onClick={() => selectPresetMode("banner_only")}
              icon={<Monitor className="w-3.5 h-3.5" />}
            >
              Banner Ads Only
            </Button>
            <Button
              size="sm"
              variant={adConfig.adsEnabled && adConfig.adMode === "video_only" ? "primary" : "outline"}
              disabled={configLoading || configSaving}
              onClick={() => selectPresetMode("video_only")}
              icon={<Tv className="w-3.5 h-3.5" />}
            >
              Video Ads Only (Interstitial + Rewarded)
            </Button>
            <Button
              size="sm"
              variant={adConfig.adsEnabled && adConfig.adMode === "app_open_only" ? "primary" : "outline"}
              disabled={configLoading || configSaving}
              onClick={() => selectPresetMode("app_open_only")}
              icon={<Smartphone className="w-3.5 h-3.5" />}
            >
              App Open Ads Only
            </Button>
          </div>

          {/* Granular Format Switches */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
            {[
              {
                key: "bannerEnabled" as const,
                label: "Banner Ads",
                desc: "Home & list footer banners",
                icon: <Monitor className="w-4 h-4 text-sky-400" />,
              },
              {
                key: "interstitialEnabled" as const,
                label: "Interstitial Video",
                desc: "Full-screen transition ads",
                icon: <Tv className="w-4 h-4 text-violet-400" />,
              },
              {
                key: "rewardedEnabled" as const,
                label: "Rewarded Video",
                desc: "Watch video for AI credits",
                icon: <DollarSign className="w-4 h-4 text-amber-400" />,
              },
              {
                key: "appOpenEnabled" as const,
                label: "App Open Ads",
                desc: "Cold start & resume ads",
                icon: <Smartphone className="w-4 h-4 text-emerald-400" />,
              },
              {
                key: "nativeEnabled" as const,
                label: "Native Inline Ads",
                desc: "Inline library list cards",
                icon: <Layers className="w-4 h-4 text-cyan-400" />,
              },
            ].map((item) => {
              const checked = adConfig.adsEnabled && adConfig[item.key];
              return (
                <button
                  key={item.key}
                  type="button"
                  disabled={configLoading || configSaving}
                  onClick={() => {
                    const updated: GlobalAdControlConfig = {
                      ...adConfig,
                      adsEnabled: true,
                      adMode: "custom",
                      [item.key]: !checked,
                    };
                    if (
                      !updated.bannerEnabled &&
                      !updated.interstitialEnabled &&
                      !updated.rewardedEnabled &&
                      !updated.appOpenEnabled &&
                      !updated.nativeEnabled
                    ) {
                      updated.adsEnabled = false;
                      updated.adMode = "disabled";
                    }
                    setAdConfig(updated);
                  }}
                  className={`text-left p-3 rounded-xl border transition-all ${
                    checked
                      ? "bg-slate-900/90 border-cyan-500/40 shadow-sm"
                      : "bg-slate-950/60 border-slate-800 opacity-75"
                  }`}
                >
                  <div className="flex items-center justify-between mb-1.5">
                    {item.icon}
                    <span
                      className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${
                        checked
                          ? "bg-emerald-500/20 text-emerald-300 border border-emerald-500/30"
                          : "bg-slate-800 text-slate-400 border border-slate-700"
                      }`}
                    >
                      {checked ? "ON" : "OFF"}
                    </span>
                  </div>
                  <div className="text-xs font-semibold text-slate-100">{item.label}</div>
                  <div className="text-[11px] text-slate-400 mt-0.5">{item.desc}</div>
                </button>
              );
            })}
          </div>

          {/* Granular Activity & Placement Rules */}
          <div className="pt-2">
            <h4 className="text-xs font-bold text-slate-300 uppercase tracking-wider mb-2 flex items-center gap-1.5">
              <Sliders className="w-3.5 h-3.5 text-cyan-400" />
              Granular Activity & Placement Rules (Anti-Intrusive Engine)
            </h4>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
              {[
                {
                  key: "folderExitAdsEnabled" as const,
                  label: "Folder Exit Ads",
                  desc: "Show interstitial when exiting folder (Recommended: OFF)",
                  badge: "Friction Point",
                },
                {
                  key: "checklistItemAdsEnabled" as const,
                  label: "Checklist Item Ads",
                  desc: "Show interstitial on checklist task toggle (Recommended: OFF)",
                  badge: "Friction Point",
                },
                {
                  key: "folderCreateAdsEnabled" as const,
                  label: "Folder Create Ads",
                  desc: "Show interstitial after creating a new folder",
                  badge: "Major Action",
                },
                {
                  key: "documentImportAdsEnabled" as const,
                  label: "Document Import Ads",
                  desc: "Show interstitial after scan or document import",
                  badge: "Major Action",
                },
              ].map((p) => {
                const checked = Boolean(adConfig[p.key]);
                return (
                  <button
                    key={p.key}
                    type="button"
                    disabled={configLoading || configSaving}
                    onClick={() => {
                      setAdConfig({
                        ...adConfig,
                        adMode: "custom",
                        [p.key]: !checked,
                      });
                    }}
                    className={`text-left p-3 rounded-xl border transition-all cursor-pointer ${
                      checked
                        ? "bg-slate-900 border-amber-500/40 shadow-sm"
                        : "bg-slate-950/80 border-slate-800"
                    }`}
                  >
                    <div className="flex items-center justify-between mb-1.5">
                      <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider">{p.badge}</span>
                      <span
                        className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${
                          checked
                            ? "bg-emerald-500/20 text-emerald-300 border border-emerald-500/30"
                            : "bg-slate-800 text-slate-400 border border-slate-700"
                        }`}
                      >
                        {checked ? "ENABLED" : "DISABLED"}
                      </span>
                    </div>
                    <div className="text-xs font-semibold text-slate-100">{p.label}</div>
                    <div className="text-[11px] text-slate-400 mt-0.5 leading-relaxed">{p.desc}</div>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pt-1">
            <div className="text-xs text-slate-400">
              {adConfig.updatedAt
                ? `Last updated: ${new Date(adConfig.updatedAt).toLocaleString()}${adConfig.updatedBy ? ` by ${adConfig.updatedBy}` : ""}`
                : "Changes take effect in real time on connected Android devices."}
            </div>
            <Button
              size="sm"
              variant="primary"
              loading={configSaving}
              disabled={configLoading}
              onClick={() => applyAdConfig(adConfig)}
              icon={<Save className="w-3.5 h-3.5" />}
            >
              Save Custom Ad Rules
            </Button>
          </div>

          {configFeedback && (
            <div
              className={`rounded-xl p-3 text-xs border ${
                configFeedback.type === "success"
                  ? "bg-emerald-500/10 border-emerald-500/30 text-emerald-300"
                  : "bg-rose-500/10 border-rose-500/30 text-rose-300"
              }`}
            >
              {configFeedback.text}
            </div>
          )}
        </CardContent>
      </Card>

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
          <div className="bg-amber-500/10 border border-amber-500/30 rounded-xl p-4 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 text-xs text-amber-200">
            <div className="flex items-center gap-2.5">
              <AlertCircle className="w-5 h-5 text-amber-400 shrink-0" />
              <div>
                <span className="font-bold text-white block">AdMob Earnings API Credentials Not Configured</span>
                <span>The Live Remote Ad Controls above are fully operational via Firestore! To query live publisher revenue metrics directly on this page, configure server OAuth credentials.</span>
              </div>
            </div>
            <Button
              size="sm"
              variant="outline"
              onClick={() => {
                setPreviewMode(true);
                fetchAdMob(true);
              }}
              icon={<Eye className="w-3.5 h-3.5" />}
              className="text-xs shrink-0 text-amber-300 border-amber-500/40 hover:bg-amber-500/10"
            >
              View Analytics Preview
            </Button>
          </div>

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
