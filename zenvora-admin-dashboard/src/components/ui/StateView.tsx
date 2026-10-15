import React from "react";
import { AlertCircle, Link2Off, RefreshCw, Database, ExternalLink, ShieldCheck } from "lucide-react";
import { Button } from "./Button";
import { Card, CardContent } from "./Card";

export type ViewState = "not_connected" | "loading" | "empty" | "error" | "ready";

interface StateViewProps {
  state: ViewState;
  title?: string;
  description?: string;
  missingKeys?: string[];
  consoleLink?: string;
  consoleLabel?: string;
  onRetry?: () => void;
  errorDetail?: string;
  children?: React.ReactNode;
}

export function StateView({
  state,
  title,
  description,
  missingKeys = [],
  consoleLink,
  consoleLabel = "Open Console",
  onRetry,
  errorDetail,
  children,
}: StateViewProps) {
  if (state === "ready") {
    return <>{children}</>;
  }

  if (state === "loading") {
    return (
      <div className="flex flex-col items-center justify-center py-20 px-4 text-center">
        <div className="relative flex items-center justify-center w-12 h-12 mb-4">
          <div className="absolute w-12 h-12 border-2 border-slate-700 rounded-full" />
          <div className="absolute w-12 h-12 border-2 border-zenvora-cyan border-t-transparent rounded-full animate-spin" />
        </div>
        <h4 className="text-sm font-semibold text-slate-200">{title || "Loading telemetry data..."}</h4>
        <p className="text-xs text-slate-400 mt-1 max-w-sm">
          {description || "Connecting to Google Cloud and Firebase services. Please wait..."}
        </p>
      </div>
    );
  }

  if (state === "not_connected") {
    return (
      <Card glass className="border-dashed border-slate-700/80">
        <CardContent className="flex flex-col items-center text-center py-12 px-6">
          <div className="w-12 h-12 rounded-xl bg-slate-800/80 flex items-center justify-center text-slate-400 mb-4 border border-slate-700">
            <Link2Off className="w-6 h-6 text-amber-400" />
          </div>
          <h3 className="text-base font-semibold text-slate-100">{title || "Service Not Connected"}</h3>
          <p className="text-xs text-slate-400 mt-2 max-w-md leading-relaxed">
            {description ||
              "This module is awaiting API credentials or OAuth setup. Configure the required environment variables to enable direct reporting."}
          </p>

          {missingKeys.length > 0 && (
            <div className="mt-5 w-full max-w-md bg-slate-950/60 rounded-lg p-3.5 border border-slate-800 text-left">
              <span className="text-[11px] font-medium text-slate-400 uppercase tracking-wider block mb-2">
                Required Environment Configuration
              </span>
              <ul className="space-y-1.5">
                {missingKeys.map((key) => (
                  <li key={key} className="text-xs font-mono text-amber-300 flex items-center gap-1.5">
                    <span className="w-1.5 h-1.5 rounded-full bg-amber-400" />
                    {key}
                  </li>
                ))}
              </ul>
            </div>
          )}

          <div className="flex flex-wrap items-center justify-center gap-3 mt-6">
            {consoleLink && (
              <a
                href={consoleLink}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 px-4 py-2 text-xs font-medium bg-slate-800 text-slate-200 hover:text-white hover:bg-slate-700 rounded-lg border border-slate-700 transition-colors"
              >
                <span>{consoleLabel}</span>
                <ExternalLink className="w-3.5 h-3.5 text-slate-400" />
              </a>
            )}
            {onRetry && (
              <Button size="sm" variant="outline" onClick={onRetry} icon={<RefreshCw className="w-3.5 h-3.5" />}>
                Check Connection
              </Button>
            )}
          </div>
        </CardContent>
      </Card>
    );
  }

  if (state === "empty") {
    return (
      <Card glass className="border-dashed border-slate-800">
        <CardContent className="flex flex-col items-center text-center py-12 px-6">
          <div className="w-12 h-12 rounded-xl bg-slate-800/60 flex items-center justify-center text-slate-400 mb-4 border border-slate-800">
            <Database className="w-6 h-6 text-slate-400" />
          </div>
          <h3 className="text-base font-semibold text-slate-200">{title || "No Data Available"}</h3>
          <p className="text-xs text-slate-400 mt-2 max-w-md">
            {description ||
              "No telemetry events or reports were recorded for the specified criteria or date range."}
          </p>
          {onRetry && (
            <div className="mt-5">
              <Button size="sm" variant="outline" onClick={onRetry} icon={<RefreshCw className="w-3.5 h-3.5" />}>
                Refresh Data
              </Button>
            </div>
          )}
        </CardContent>
      </Card>
    );
  }

  // Error state
  return (
    <Card className="border-red-500/30 bg-red-950/10">
      <CardContent className="flex flex-col items-center text-center py-10 px-6">
        <div className="w-12 h-12 rounded-xl bg-red-500/10 flex items-center justify-center text-red-400 mb-4 border border-red-500/20">
          <AlertCircle className="w-6 h-6 text-red-400" />
        </div>
        <h3 className="text-base font-semibold text-red-200">{title || "Failed to Load Service Data"}</h3>
        <p className="text-xs text-slate-300 mt-2 max-w-md">
          {description || "An error occurred while contacting the upstream API endpoint."}
        </p>

        {errorDetail && (
          <div className="mt-4 w-full max-w-md bg-slate-950/80 rounded-lg p-3 border border-red-900/40 text-left">
            <p className="text-[11px] font-mono text-red-300 break-words">{errorDetail}</p>
          </div>
        )}

        <div className="flex items-center gap-3 mt-6">
          {onRetry && (
            <Button size="sm" variant="primary" onClick={onRetry} icon={<RefreshCw className="w-3.5 h-3.5" />}>
              Retry Request
            </Button>
          )}
          {consoleLink && (
            <a
              href={consoleLink}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-medium text-slate-300 hover:text-white bg-slate-800 rounded-lg border border-slate-700 transition-colors"
            >
              <span>{consoleLabel}</span>
              <ExternalLink className="w-3.5 h-3.5" />
            </a>
          )}
        </div>
      </CardContent>
    </Card>
  );
}
