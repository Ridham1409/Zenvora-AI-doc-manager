"use client";

import React, { useState } from "react";
import { DashboardLayout } from "../../components/layout/DashboardLayout";
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from "../../components/ui/Card";
import { MetricCard } from "../../components/ui/MetricCard";
import { Badge } from "../../components/ui/Badge";
import { Button } from "../../components/ui/Button";
import {
  Flame,
  ExternalLink,
  ShieldCheck,
  AlertTriangle,
  Database,
  CheckCircle2,
  HelpCircle,
  Copy,
  Check,
} from "lucide-react";
import { CONSOLE_DEEP_LINKS, ZENVORA_APP_PACKAGE, ZENVORA_PROJECT_ID } from "../../lib/firebase/config";

export default function CrashlyticsPage() {
  const [copied, setCopied] = useState(false);

  const copyUrl = () => {
    navigator.clipboard.writeText(CONSOLE_DEEP_LINKS.crashlytics);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  return (
    <DashboardLayout
      title="Firebase Crashlytics"
      subtitle="Application stability, fatal crash tracking, and ANR diagnostics"
      actions={
        <a
          href={CONSOLE_DEEP_LINKS.crashlytics}
          target="_blank"
          rel="noopener noreferrer"
        >
          <Button size="sm" variant="primary" icon={<ExternalLink className="w-3.5 h-3.5" />}>
            Open Live Crashlytics
          </Button>
        </a>
      }
    >
      {/* Console Direct Access Banner */}
      <Card glass className="border-amber-500/30 bg-gradient-to-r from-amber-950/20 via-slate-900 to-slate-950">
        <CardContent className="p-6">
          <div className="flex flex-col lg:flex-row items-start lg:items-center justify-between gap-5">
            <div className="space-y-2">
              <div className="flex items-center gap-2.5">
                <div className="w-10 h-10 rounded-xl bg-amber-500/20 border border-amber-500/40 flex items-center justify-center text-amber-400">
                  <Flame className="w-5 h-5" />
                </div>
                <div>
                  <h3 className="text-base font-semibold text-slate-100 flex items-center gap-2">
                    Direct Console Integration Active
                    <Badge variant="connected" dot>Live</Badge>
                  </h3>
                  <p className="text-xs text-slate-400">
                    Target App: <span className="font-mono text-amber-300">{ZENVORA_APP_PACKAGE}</span> | Project: <span className="font-mono text-slate-300">{ZENVORA_PROJECT_ID}</span>
                  </p>
                </div>
              </div>
              <p className="text-xs text-slate-300 max-w-2xl leading-relaxed">
                Raw crash stack traces and ANRs are routed exclusively to the official Firebase Crashlytics
                console to prevent leaking user device identifiers or log data to third-party servers.
              </p>
            </div>

            <div className="flex items-center gap-3 shrink-0">
              <Button size="sm" variant="outline" onClick={copyUrl} icon={copied ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}>
                {copied ? "Copied" : "Copy Deep Link"}
              </Button>
              <a href={CONSOLE_DEEP_LINKS.crashlytics} target="_blank" rel="noopener noreferrer">
                <Button size="sm" variant="primary" icon={<ExternalLink className="w-3.5 h-3.5" />}>
                  View Console
                </Button>
              </a>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Target Stability Benchmarks */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <MetricCard
          title="Crash-Free Users SLA"
          value="99.9%"
          subtitle="Target stability threshold"
          badgeText="Target"
          badgeVariant="connected"
          icon={<ShieldCheck className="w-5 h-5 text-emerald-400" />}
        />
        <MetricCard
          title="Crash-Free Sessions SLA"
          value="99.95%"
          subtitle="Foreground execution goal"
          badgeText="Target"
          badgeVariant="info"
          icon={<CheckCircle2 className="w-5 h-5 text-cyan-400" />}
        />
        <MetricCard
          title="ANR Threshold"
          value="< 0.10%"
          subtitle="Application Not Responding"
          badgeText="Performance"
          badgeVariant="warning"
          icon={<AlertTriangle className="w-5 h-5 text-amber-400" />}
        />
        <MetricCard
          title="Direct BigQuery API"
          value="Optional"
          subtitle="Free tier export available"
          badgeText="GCP"
          badgeVariant="neutral"
          icon={<Database className="w-5 h-5 text-slate-400" />}
        />
      </div>

      {/* Stability Architecture & Safe Handling */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card glass>
          <CardHeader>
            <div>
              <CardTitle className="text-sm">Crash Hardening Safeguards</CardTitle>
              <CardDescription>Implemented in the native Android Kotlin application.</CardDescription>
            </div>
          </CardHeader>
          <CardContent className="space-y-3.5 text-xs">
            <div className="p-3 rounded-lg bg-slate-950/60 border border-slate-800 flex items-start gap-3">
              <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
              <div>
                <span className="font-semibold text-slate-200">SAF Security Exception Handling</span>
                <p className="text-slate-400 mt-0.5">
                  Gracefully catches <code className="text-amber-300">SecurityException</code> and invalid persistable URI permissions with automatic relink prompts.
                </p>
              </div>
            </div>

            <div className="p-3 rounded-lg bg-slate-950/60 border border-slate-800 flex items-start gap-3">
              <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
              <div>
                <span className="font-semibold text-slate-200">Out-of-Memory (OOM) Bitmap Bounds</span>
                <p className="text-slate-400 mt-0.5">
                  Subsamples camera bitmaps with <code className="text-amber-300">inSampleSize</code> and strictly recycles native PDF renderer bitmaps off the main thread.
                </p>
              </div>
            </div>

            <div className="p-3 rounded-lg bg-slate-950/60 border border-slate-800 flex items-start gap-3">
              <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
              <div>
                <span className="font-semibold text-slate-200">Zero PII Crash Logging</span>
                <p className="text-slate-400 mt-0.5">
                  Document filenames, user notes, and OCR text are never logged into Crashlytics custom keys.
                </p>
              </div>
            </div>
          </CardContent>
        </Card>

        {/* BigQuery Export Guide */}
        <Card glass>
          <CardHeader>
            <div>
              <CardTitle className="text-sm flex items-center gap-2">
                <Database className="w-4 h-4 text-zenvora-cyan" />
                BigQuery Export Integration
              </CardTitle>
              <CardDescription>Step 3 roadmap for querying raw crash statistics in SQL.</CardDescription>
            </div>
          </CardHeader>
          <CardContent className="space-y-4 text-xs">
            <p className="text-slate-300 leading-relaxed">
              If your team requires programmatic crash reports directly in this web dashboard (without opening the Firebase Console), you can link Crashlytics to BigQuery:
            </p>

            <ol className="list-decimal list-inside space-y-2 text-slate-400">
              <li>
                Navigate to <a href={`https://console.firebase.google.com/project/${ZENVORA_PROJECT_ID}/settings/integrations`} target="_blank" rel="noopener noreferrer" className="text-zenvora-cyan underline">Project Settings &gt; Integrations</a> in Firebase Console.
              </li>
              <li>Locate <strong>BigQuery</strong> and click <strong>Link</strong>.</li>
              <li>Enable the <strong>Crashlytics</strong> export dataset.</li>
              <li>
                BigQuery offers a generous free tier (10 GB storage and 1 TB queries per month free).
              </li>
            </ol>

            <div className="p-3 rounded-lg bg-slate-950/80 border border-slate-800 text-[11px] text-slate-400 flex items-center gap-2">
              <HelpCircle className="w-4 h-4 text-zenvora-cyan shrink-0" />
              <span>
                Enabling BigQuery export is optional. The direct Firebase Console link above provides comprehensive real-time reports with zero extra setup.
              </span>
            </div>
          </CardContent>
        </Card>
      </div>
    </DashboardLayout>
  );
}
