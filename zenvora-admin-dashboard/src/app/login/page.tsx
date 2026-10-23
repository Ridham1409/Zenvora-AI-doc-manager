"use client";

import React, { useState, useEffect } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "../../lib/auth/auth-context";
import { Layers, ShieldCheck, AlertCircle, ArrowRight, Lock } from "lucide-react";
import { Button } from "../../components/ui/Button";

export default function LoginPage() {
  const { user, isAuthorizedAdmin, signInWithGoogle, loading, authError } = useAuth();
  const router = useRouter();

  const [isSigningIn, setIsSigningIn] = useState(false);
  const [localError, setLocalError] = useState<string | null>(null);

  useEffect(() => {
    if (user && isAuthorizedAdmin && !loading) {
      router.replace("/");
    }
  }, [user, isAuthorizedAdmin, loading, router]);

  const handleGoogleSignIn = async () => {
    setIsSigningIn(true);
    setLocalError(null);

    try {
      await signInWithGoogle();
      router.push("/");
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : "Failed to sign in with Google";
      if (!msg.includes("popup-closed-by-user")) {
        setLocalError(msg);
      }
    } finally {
      setIsSigningIn(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-950 flex flex-col justify-center items-center p-4 relative overflow-hidden">
      {/* Dynamic Background Gradients */}
      <div className="absolute top-1/4 -left-32 w-96 h-96 bg-indigo-600/15 rounded-full blur-3xl pointer-events-none" />
      <div className="absolute bottom-1/4 -right-32 w-96 h-96 bg-cyan-500/15 rounded-full blur-3xl pointer-events-none" />

      <div className="w-full max-w-md z-10">
        {/* Brand Header */}
        <div className="text-center mb-8">
          <div className="w-14 h-14 rounded-2xl bg-gradient-to-tr from-indigo-600 via-blue-600 to-cyan-400 flex items-center justify-center text-white shadow-xl shadow-indigo-500/25 mx-auto mb-4 border border-white/10">
            <Layers className="w-7 h-7" />
          </div>
          <h1 className="text-3xl font-extrabold tracking-tight text-white font-mono">ZENVORA</h1>
          <p className="text-xs font-semibold text-cyan-400 uppercase tracking-widest mt-1">
            Super-Admin Control Console
          </p>
        </div>

        {/* Login Card */}
        <div className="bg-slate-900/90 backdrop-blur-2xl border border-slate-800 rounded-2xl p-7 sm:p-9 shadow-2xl shadow-black/60">
          <div className="mb-6 text-center">
            <h2 className="text-lg font-bold text-slate-100">Super-Admin Sign In</h2>
            <p className="text-xs text-slate-400 mt-1.5 leading-relaxed">
              Direct Google Authentication. No 2FA passwords or SMS codes required.
            </p>
          </div>

          {(localError || authError) && (
            <div className="mb-6 p-3.5 rounded-xl bg-red-500/10 border border-red-500/30 flex items-start gap-3 text-xs text-red-300">
              <AlertCircle className="w-4 h-4 text-red-400 shrink-0 mt-0.5" />
              <span>{localError || authError}</span>
            </div>
          )}

          {/* Single Google Sign-in Button */}
          <button
            onClick={handleGoogleSignIn}
            disabled={isSigningIn || loading}
            type="button"
            className="w-full h-12 flex items-center justify-center gap-3 bg-white hover:bg-slate-100 text-slate-900 font-semibold text-sm rounded-xl shadow-lg shadow-white/5 transition-all transform active:scale-[0.98] disabled:opacity-50 disabled:cursor-not-allowed"
          >
            {/* Google Colorful G SVG Logo */}
            <svg className="w-5 h-5 shrink-0" viewBox="0 0 24 24">
              <path
                fill="#4285F4"
                d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
              />
              <path
                fill="#34A853"
                d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
              />
              <path
                fill="#FBBC05"
                d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.06H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.94l2.85-2.22.81-.63z"
              />
              <path
                fill="#EA4335"
                d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.06l3.66 2.84c.87-2.6 3.3-4.52 6.16-4.52z"
              />
            </svg>
            <span>{isSigningIn ? "Signing In with Google..." : "Sign In with Google"}</span>
          </button>

          {/* Allowed Accounts Notice */}
          <div className="mt-7 pt-5 border-t border-slate-800 text-center">
            <div className="inline-flex items-center gap-1.5 text-[11px] text-slate-400 font-medium">
              <Lock className="w-3.5 h-3.5 text-cyan-400" />
              <span>Strict Allowlist Enforced:</span>
            </div>
            <div className="mt-2 space-y-1 text-[11px] text-slate-300 font-mono">
              <div className="bg-slate-950/80 px-2.5 py-1 rounded-md border border-slate-800/80 inline-block mx-1">
                ridhambhavnagariya@gmail.com
              </div>
              <div className="bg-slate-950/80 px-2.5 py-1 rounded-md border border-slate-800/80 inline-block mx-1">
                help@xpeartz.com
              </div>
            </div>
          </div>
        </div>

        {/* Footer Guarantee */}
        <div className="text-center mt-6 text-xs text-slate-500">
          <span>Sovereign Local-First Document Privacy • Zero Document Cloud Transfer</span>
        </div>
      </div>
    </div>
  );
}
