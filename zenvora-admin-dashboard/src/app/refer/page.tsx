"use client";

import React, { useEffect, useState } from "react";
import { Sparkles, Download, ShieldCheck, Zap, Bot, ArrowRight, ExternalLink } from "lucide-react";

export default function ReferralRedirectPage() {
  const [referralCode, setReferralCode] = useState<string>("");
  const [playStoreUrl, setPlayStoreUrl] = useState<string>(
    "https://play.google.com/store/apps/details?id=com.xpeartz.zenvora"
  );
  const [hasRedirected, setHasRedirected] = useState(false);

  useEffect(() => {
    if (typeof window === "undefined") return;

    const params = new URLSearchParams(window.location.search);
    const code = params.get("code") || params.get("ref") || "";
    setReferralCode(code);

    const targetUrl = code
      ? `https://play.google.com/store/apps/details?id=com.xpeartz.zenvora&referrer=utm_source%3Dzenvora%26utm_campaign%3D${encodeURIComponent(code)}`
      : "https://play.google.com/store/apps/details?id=com.xpeartz.zenvora";

    setPlayStoreUrl(targetUrl);

    // Automatically redirect to Google Play Store after a short delay
    const timer = setTimeout(() => {
      setHasRedirected(true);
      window.location.href = targetUrl;
    }, 800);

    return () => clearTimeout(timer);
  }, []);

  const handleManualOpen = () => {
    window.location.href = playStoreUrl;
  };

  return (
    <div className="min-h-screen bg-[#090D16] text-white flex flex-col items-center justify-center p-4 selection:bg-cyan-500 selection:text-black">
      {/* Glow Backdrops */}
      <div className="fixed inset-0 overflow-hidden pointer-events-none">
        <div className="absolute top-1/4 left-1/2 -translate-x-1/2 w-[500px] h-[500px] bg-blue-600/15 rounded-full blur-[140px]" />
        <div className="absolute bottom-1/4 left-1/2 -translate-x-1/2 w-[400px] h-[400px] bg-cyan-500/10 rounded-full blur-[120px]" />
      </div>

      <div className="relative z-10 max-w-md w-full text-center space-y-6 bg-slate-900/70 border border-slate-800/80 p-6 sm:p-8 rounded-3xl backdrop-blur-xl shadow-2xl shadow-blue-950/40">
        {/* App Logo */}
        <div className="mx-auto w-20 h-20 rounded-2xl bg-gradient-to-tr from-blue-600 via-cyan-500 to-indigo-600 p-0.5 shadow-xl shadow-cyan-500/25 flex items-center justify-center">
          <div className="w-full h-full bg-[#0B132B] rounded-2xl flex items-center justify-center">
            <span className="text-3xl font-black bg-gradient-to-r from-blue-400 via-cyan-300 to-white bg-clip-text text-transparent">
              Z
            </span>
          </div>
        </div>

        {/* Title & Pitch */}
        <div className="space-y-2">
          <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-cyan-950/80 border border-cyan-800/60 text-cyan-400 text-xs font-semibold tracking-wide">
            <Sparkles className="w-3.5 h-3.5" />
            <span>ZENVORA AI DOCUMENT MANAGER</span>
          </div>
          <h1 className="text-2xl sm:text-3xl font-black tracking-tight text-white leading-tight">
            Read & Chat with PDFs <br />
            <span className="bg-gradient-to-r from-cyan-400 to-blue-500 bg-clip-text text-transparent">
              Instantly with AI
            </span>
          </h1>
          <p className="text-xs sm:text-sm text-slate-400 leading-relaxed max-w-xs mx-auto">
            Someone shared a document with you via Zenvora! Download Zenvora to unlock on-device AI document chat, instant summaries, and zero-lag reading.
          </p>
        </div>

        {/* Highlights */}
        <div className="grid grid-cols-3 gap-2.5 py-2 text-left">
          <div className="p-3 rounded-xl bg-slate-950/60 border border-slate-800/70 space-y-1">
            <Bot className="w-4 h-4 text-cyan-400" />
            <div className="text-[11px] font-bold text-white">Ask Zen AI</div>
            <div className="text-[10px] text-slate-400">Summarize & chat with PDFs</div>
          </div>
          <div className="p-3 rounded-xl bg-slate-950/60 border border-slate-800/70 space-y-1">
            <Zap className="w-4 h-4 text-amber-400" />
            <div className="text-[11px] font-bold text-white">5ms Zero Lag</div>
            <div className="text-[10px] text-slate-400">Continuous smooth pinch zoom</div>
          </div>
          <div className="p-3 rounded-xl bg-slate-950/60 border border-slate-800/70 space-y-1">
            <ShieldCheck className="w-4 h-4 text-emerald-400" />
            <div className="text-[11px] font-bold text-white">100% Privacy</div>
            <div className="text-[10px] text-slate-400">Never leaves your phone</div>
          </div>
        </div>

        {/* Action Button */}
        <div className="space-y-3 pt-1">
          <button
            onClick={handleManualOpen}
            className="w-full py-3.5 px-6 rounded-2xl bg-gradient-to-r from-blue-600 via-cyan-500 to-blue-500 hover:from-blue-500 hover:to-cyan-400 text-white font-bold text-sm tracking-wide shadow-xl shadow-cyan-500/25 flex items-center justify-center gap-2.5 transition-all transform active:scale-[0.98]"
          >
            <Download className="w-4 h-4" />
            <span>Install on Google Play</span>
            <ExternalLink className="w-3.5 h-3.5 opacity-80" />
          </button>

          <p className="text-[11px] text-slate-500 flex items-center justify-center gap-1.5">
            <span className="w-2 h-2 rounded-full bg-cyan-400 animate-pulse" />
            <span>Redirecting directly to Google Play Store...</span>
          </p>
        </div>

        {referralCode && (
          <div className="pt-2 border-t border-slate-800/60 text-[10px] text-slate-500 font-mono">
            Referral Code: <span className="text-cyan-400 font-semibold">{referralCode}</span>
          </div>
        )}
      </div>

      {/* Footer */}
      <footer className="mt-8 text-xs text-slate-600">
        &copy; {new Date().getFullYear()} Zenvora AI Document Manager. All rights reserved.
      </footer>
    </div>
  );
}
