"use client";

import React, { useState } from "react";
import { DashboardLayout } from "../../components/layout/DashboardLayout";
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from "../../components/ui/Card";
import { MetricCard } from "../../components/ui/MetricCard";
import { Badge } from "../../components/ui/Badge";
import { Button } from "../../components/ui/Button";
import {
  Zap,
  ExternalLink,
  Clock,
  Gauge,
  Activity,
  CheckCircle2,
  Copy,
  Check,
  Cpu,
} from "lucide-react";
import { CONSOLE_DEEP_LINKS, ZENVORA_APP_PACKAGE, ZENVORA_PROJECT_ID } from "../../lib/firebase/config";

export default function PerformancePage() {
  const [copied, setCopied] = useState(false);

  const copyUrl = () => {
    navigator.clipboard.writeText(CONSOLE_DEEP_LINKS.performance);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  return (
    <DashboardLayout
      title="Performance Monitoring"
      subtitle="App cold start, screen rendering frame rates, and memory efficiency"
      actions={
        <a
          href={CONSOLE_DEEP_LINKS.performance}
          target="_blank"
          rel="noopener noreferrer"
        >
          <Button size="sm" variant="primary" icon={<ExternalLink className="w-3.5 h-3.5" />}>
            Open Performance Console
          </Button>
        </a>
      }
    >
      {/* Console Direct Access Banner */}
      <Card glass className="border-cyan-500/30 bg-gradient-to-r from-blue-950/20 via-slate-900 to-slate-950">
        <CardContent className="p-6">
          <div className="flex flex-col lg:flex-row items-start lg:items-center justify-between gap-5">
            <div className="space-y-2">
              <div className="flex items-center gap-2.5">
                <div className="w-10 h-10 rounded-xl bg-cyan-500/20 border border-cyan-500/40 flex items-center justify-center text-cyan-400">
                  <Zap className="w-5 h-5" />
                </div>
                <div>
                  <h3 className="text-base font-semibold text-slate-100 flex items-center gap-2">
                    Firebase Performance Monitoring SDK Active
                    <Badge variant="connected" dot>Instrumented</Badge>
                  </h3>
                  <p className="text-xs text-slate-400">
                    App: <span className="font-mono text-cyan-300">{ZENVORA_APP_PACKAGE}</span> | Project: <span className="font-mono text-slate-300">{ZENVORA_PROJECT_ID}</span>
                  </p>
                </div>
              </div>
              <p className="text-xs text-slate-300 max-w-2xl leading-relaxed">
                Automatic traces track cold app launch duration, slow rendering frames, and background CPU utilization across all Android devices in production.
              </p>
            </div>

            <div className="flex items-center gap-3 shrink-0">
              <Button size="sm" variant="outline" onClick={copyUrl} icon={copied ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}>
                {copied ? "Copied" : "Copy Link"}
              </Button>
              <a href={CONSOLE_DEEP_LINKS.performance} target="_blank" rel="noopener noreferrer">
                <Button size="sm" variant="primary" icon={<ExternalLink className="w-3.5 h-3.5" />}>
                  View Console
                </Button>
              </a>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Target Performance Benchmarks */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <MetricCard
          title="Cold Start Target (p90)"
          value="< 800ms"
          subtitle="Splash to first interactive frame"
          badgeText="Target"
          badgeVariant="connected"
          icon={<Clock className="w-5 h-5 text-cyan-400" />}
        />
        <MetricCard
          title="Frozen Frames Target"
          value="< 0.1%"
          subtitle="Frames taking > 700ms"
          badgeText="SLA"
          badgeVariant="info"
          icon={<Gauge className="w-5 h-5 text-indigo-400" />}
        />
        <MetricCard
          title="Slow Frames Target"
          value="< 2.0%"
          subtitle="Frames taking > 16ms (60 FPS)"
          badgeText="SLA"
          badgeVariant="connected"
          icon={<Activity className="w-5 h-5 text-emerald-400" />}
        />
        <MetricCard
          title="PDF Render Latency"
          value="< 120ms"
          subtitle="Off-thread page rasterization"
          badgeText="Internal"
          badgeVariant="info"
          icon={<Cpu className="w-5 h-5 text-blue-400" />}
        />
      </div>

      {/* Trace Instrumentation Details */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card glass>
          <CardHeader>
            <div>
              <CardTitle className="text-sm">Automated Traces Monitored</CardTitle>
              <CardDescription>Tracked out-of-the-box by Firebase Performance Plugin.</CardDescription>
            </div>
          </CardHeader>
          <CardContent className="space-y-3.5 text-xs">
            <div className="p-3 rounded-lg bg-slate-950/60 border border-slate-800 flex items-start gap-3">
              <CheckCircle2 className="w-4 h-4 text-cyan-400 shrink-0 mt-0.5" />
              <div>
                <span className="font-semibold text-slate-200 font-mono">_app_start</span>
                <p className="text-slate-400 mt-0.5">
                  Measures the time between when the user launches Zenvora and when the main library screen renders.
                </p>
              </div>
            </div>

            <div className="p-3 rounded-lg bg-slate-950/60 border border-slate-800 flex items-start gap-3">
              <CheckCircle2 className="w-4 h-4 text-cyan-400 shrink-0 mt-0.5" />
              <div>
                <span className="font-semibold text-slate-200 font-mono">_activity_screen_rendering</span>
                <p className="text-slate-400 mt-0.5">
                  Automatically flags slow or frozen frames in the PDF Viewer, Auto Scanner, and Page Selection Gallery.
                </p>
              </div>
            </div>

            <div className="p-3 rounded-lg bg-slate-950/60 border border-slate-800 flex items-start gap-3">
              <CheckCircle2 className="w-4 h-4 text-cyan-400 shrink-0 mt-0.5" />
              <div>
                <span className="font-semibold text-slate-200 font-mono">_network_request_telemetry</span>
                <p className="text-slate-400 mt-0.5">
                  Monitors payload size and HTTP response latency for ad requests and telemetry without inspecting payload contents.
                </p>
              </div>
            </div>
          </CardContent>
        </Card>

        <Card glass>
          <CardHeader>
            <div>
              <CardTitle className="text-sm">Performance Optimization Checklist</CardTitle>
              <CardDescription>Implemented architecture rules in the mobile app.</CardDescription>
            </div>
          </CardHeader>
          <CardContent className="space-y-3.5 text-xs text-slate-300">
            <div className="flex items-center gap-2.5 p-2.5 rounded-lg bg-slate-950/60 border border-slate-800">
              <span className="w-2 h-2 rounded-full bg-emerald-400" />
              <span>Coroutines strictly offloaded to <code className="text-cyan-300">Dispatchers.IO</code> for PDF disk operations</span>
            </div>
            <div className="flex items-center gap-2.5 p-2.5 rounded-lg bg-slate-950/60 border border-slate-800">
              <span className="w-2 h-2 rounded-full bg-emerald-400" />
              <span>Heavy OCR processing dispatched to background worker coroutines</span>
            </div>
            <div className="flex items-center gap-2.5 p-2.5 rounded-lg bg-slate-950/60 border border-slate-800">
              <span className="w-2 h-2 rounded-full bg-emerald-400" />
              <span>Lazy thumbnail caching with LRU cache to prevent heap bloat</span>
            </div>
            <div className="flex items-center gap-2.5 p-2.5 rounded-lg bg-slate-950/60 border border-slate-800">
              <span className="w-2 h-2 rounded-full bg-emerald-400" />
              <span>Auto Scanner uses CameraX ImageAnalysis with efficient YUV-to-Bitmap bounds</span>
            </div>
          </CardContent>
        </Card>
      </div>
    </DashboardLayout>
  );
}
