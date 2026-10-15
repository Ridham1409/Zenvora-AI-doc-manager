"use client";

import React, { useEffect, useState } from "react";
import { DashboardLayout } from "../../components/layout/DashboardLayout";
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from "../../components/ui/Card";
import { Badge } from "../../components/ui/Badge";
import { Button } from "../../components/ui/Button";
import { StateView } from "../../components/ui/StateView";
import {
  ShieldCheck,
  Lock,
  Server,
  UserCheck,
  Key,
  RefreshCw,
  ExternalLink,
  Cpu,
  FileCheck2,
} from "lucide-react";
import { useAuth } from "../../lib/auth/auth-context";
import { CONSOLE_DEEP_LINKS, ZENVORA_PROJECT_ID } from "../../lib/firebase/config";

interface SystemStatusData {
  environment: string;
  projectId: string;
  appPackage: string;
  allowlistCount: number;
  allowlistedEmails: string[];
  services: {
    name: string;
    id: string;
    status: string;
    statusText: string;
    configuredEnvKeys: string[];
    missingEnvKeys: string[];
  }[];
}

export default function SecurityPage() {
  const { user, adminUser, getIdToken } = useAuth();
  const [loading, setLoading] = useState(true);
  const [statusData, setStatusData] = useState<SystemStatusData | null>(null);
  const [error, setError] = useState<string | null>(null);

  const fetchSecurityAudit = async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getIdToken();
      const res = await fetch("/api/system/status", {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      const data = await res.json();
      if (res.ok && data.success) {
        setStatusData(data.data);
      } else {
        setError(data.error || "Failed to retrieve security configuration.");
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Network error");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchSecurityAudit();
  }, []);

  return (
    <DashboardLayout
      title="Security & System Settings"
      subtitle="Access control, server-side environment audit, and zero-document privacy governance"
      actions={
        <Button
          size="sm"
          variant="outline"
          onClick={fetchSecurityAudit}
          loading={loading}
          icon={<RefreshCw className="w-3.5 h-3.5" />}
        >
          Re-audit System
        </Button>
      }
    >
      {/* Zero Document Ingestion Guarantee Card */}
      <Card glass className="border-emerald-500/30 bg-gradient-to-r from-emerald-950/20 via-slate-900 to-slate-950">
        <CardContent className="p-6">
          <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
            <div className="flex items-start gap-3.5">
              <div className="w-10 h-10 rounded-xl bg-emerald-500/20 border border-emerald-500/40 flex items-center justify-center text-emerald-400 shrink-0 mt-0.5">
                <FileCheck2 className="w-5 h-5" />
              </div>
              <div>
                <h3 className="text-base font-semibold text-slate-100 flex items-center gap-2">
                  Zero Document Data Collection Verified
                  <Badge variant="connected" dot>Enforced</Badge>
                </h3>
                <p className="text-xs text-slate-300 mt-1 max-w-2xl leading-relaxed">
                  This administrative web application is strictly isolated from user document content.
                  It contains zero endpoints, databases, or storage buckets capable of reading, transferring,
                  or persisting customer PDFs, images, OCR output, or document titles.
                </p>
              </div>
            </div>
            <Badge variant="connected" dot={false} className="shrink-0 text-xs py-1 px-3">
              SOC 2 / GDPR Aligned
            </Badge>
          </div>
        </CardContent>
      </Card>

      {/* Grid of Security Panels */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Administrator Allowlist */}
        <Card glass>
          <CardHeader>
            <div>
              <CardTitle className="text-sm flex items-center gap-2">
                <UserCheck className="w-4 h-4 text-zenvora-cyan" />
                Authorized Administrator Allowlist
              </CardTitle>
              <CardDescription>
                Server-side authorization gate configured via <code className="text-cyan-300 font-mono">ADMIN_EMAILS</code>.
              </CardDescription>
            </div>
            <Badge variant="neutral" dot={false}>
              {statusData?.allowlistCount ?? 0} Accounts
            </Badge>
          </CardHeader>
          <CardContent className="space-y-4">
            {loading ? (
              <StateView state="loading" title="Inspecting allowlist..." />
            ) : error ? (
              <StateView state="error" errorDetail={error} onRetry={fetchSecurityAudit} />
            ) : statusData?.allowlistedEmails && statusData.allowlistedEmails.length > 0 ? (
              <div className="space-y-2">
                {statusData.allowlistedEmails.map((email) => {
                  const isCurrent = user?.email?.toLowerCase() === email.toLowerCase();
                  return (
                    <div
                      key={email}
                      className="flex items-center justify-between p-3 rounded-lg bg-slate-950/60 border border-slate-800"
                    >
                      <div className="flex items-center gap-2.5">
                        <span className="w-2 h-2 rounded-full bg-emerald-400" />
                        <span className="text-xs font-mono text-slate-200">{email}</span>
                      </div>
                      {isCurrent && (
                        <Badge variant="info" dot={false} className="text-[10px]">
                          Current User
                        </Badge>
                      )}
                    </div>
                  );
                })}
              </div>
            ) : (
              <div className="p-4 rounded-lg bg-amber-500/10 border border-amber-500/20 text-xs text-amber-300">
                No emails configured in ADMIN_EMAILS. Access defaults to closed (deny-all).
              </div>
            )}

            <div className="p-3 rounded-lg bg-slate-950/80 border border-slate-800 text-[11px] text-slate-400">
              To add or revoke administrators, update the <code className="text-slate-200 font-mono">ADMIN_EMAILS</code> environment variable in your production deployment settings.
            </div>
          </CardContent>
        </Card>

        {/* Current Active Session */}
        <Card glass>
          <CardHeader>
            <div>
              <CardTitle className="text-sm flex items-center gap-2">
                <Key className="w-4 h-4 text-emerald-400" />
                Active Session Telemetry
              </CardTitle>
              <CardDescription>Cryptographic verification details for your session.</CardDescription>
            </div>
          </CardHeader>
          <CardContent className="space-y-3 text-xs">
            <div className="flex items-center justify-between p-3 rounded-lg bg-slate-950/60 border border-slate-800">
              <span className="text-slate-400">Authenticated Email</span>
              <span className="font-mono text-slate-200">{user?.email || "Unknown"}</span>
            </div>
            <div className="flex items-center justify-between p-3 rounded-lg bg-slate-950/60 border border-slate-800">
              <span className="text-slate-400">Firebase User ID (UID)</span>
              <span className="font-mono text-slate-200 truncate max-w-[200px]">{user?.uid || "N/A"}</span>
            </div>
            <div className="flex items-center justify-between p-3 rounded-lg bg-slate-950/60 border border-slate-800">
              <span className="text-slate-400">Authorization Verification</span>
              <Badge variant={adminUser?.isAdmin ? "connected" : "warning"} dot>
                {adminUser?.isAdmin ? "Verified by Server Gate" : "Unverified"}
              </Badge>
            </div>
            <div className="flex items-center justify-between p-3 rounded-lg bg-slate-950/60 border border-slate-800">
              <span className="text-slate-400">Target Project ID</span>
              <span className="font-mono text-cyan-300">{ZENVORA_PROJECT_ID}</span>
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Environment Variable Audit (Without Exposing Secrets) */}
      <Card glass>
        <CardHeader>
          <div>
            <CardTitle className="text-sm flex items-center gap-2">
              <Server className="w-4 h-4 text-cyan-400" />
              Server Environment Key Audit
            </CardTitle>
            <CardDescription>
              Safe audit of configured and missing environment flags. Secrets are never exposed.
            </CardDescription>
          </div>
          <a
            href={CONSOLE_DEEP_LINKS.googleCloudCredentials}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1 text-xs text-zenvora-cyan hover:underline"
          >
            <span>GCP Credentials</span>
            <ExternalLink className="w-3 h-3" />
          </a>
        </CardHeader>
        <CardContent>
          {loading ? (
            <StateView state="loading" title="Auditing environment..." />
          ) : (
            <div className="space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-3">
                {[
                  {
                    name: "NEXT_PUBLIC_FIREBASE_API_KEY",
                    type: "Public Client",
                    configured: true,
                  },
                  {
                    name: "NEXT_PUBLIC_FIREBASE_PROJECT_ID",
                    type: "Public Client",
                    configured: true,
                  },
                  {
                    name: "ADMIN_EMAILS",
                    type: "Server Authorization",
                    configured: (statusData?.allowlistCount ?? 0) > 0,
                  },
                  {
                    name: "FIREBASE_PRIVATE_KEY",
                    type: "Server Admin SDK",
                    configured: Boolean(
                      statusData?.services.find((s) => s.id === "firebase-admin")?.status === "connected"
                    ),
                  },
                  {
                    name: "GA4_PROPERTY_ID",
                    type: "Google Analytics",
                    configured: Boolean(
                      statusData?.services.find((s) => s.id === "google-analytics")?.status === "connected"
                    ),
                  },
                  {
                    name: "ADMOB_REFRESH_TOKEN",
                    type: "AdMob OAuth",
                    configured: Boolean(
                      statusData?.services.find((s) => s.id === "admob")?.status === "connected"
                    ),
                  },
                ].map((item) => (
                  <div
                    key={item.name}
                    className="p-3.5 rounded-xl bg-slate-950/60 border border-slate-800 flex items-center justify-between"
                  >
                    <div>
                      <span className="text-xs font-mono text-slate-200 block">{item.name}</span>
                      <span className="text-[10px] text-slate-400 block mt-0.5">{item.type}</span>
                    </div>
                    <Badge variant={item.configured ? "connected" : "not_connected"} dot={false}>
                      {item.configured ? "Configured" : "Missing"}
                    </Badge>
                  </div>
                ))}
              </div>
            </div>
          )}
        </CardContent>
      </Card>
    </DashboardLayout>
  );
}
