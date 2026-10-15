"use client";

import React, { useState, useEffect } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "../../lib/auth/auth-context";
import { Layers, Lock, ShieldCheck, AlertCircle, ArrowRight } from "lucide-react";
import { Button } from "../../components/ui/Button";

export default function LoginPage() {
  const { user, isAuthorizedAdmin, signIn, loading, authError } = useAuth();
  const router = useRouter();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    if (user && isAuthorizedAdmin && !loading) {
      router.replace("/");
    }
  }, [user, isAuthorizedAdmin, loading, router]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!email || !password) {
      setErrorMessage("Please enter both email address and password.");
      return;
    }

    setIsSubmitting(true);
    setErrorMessage(null);

    try {
      await signIn(email, password);
      router.push("/");
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : "Failed to sign in";
      if (msg.includes("auth/invalid-credential") || msg.includes("auth/wrong-password")) {
        setErrorMessage("Invalid email or password. Please verify your credentials.");
      } else if (msg.includes("auth/user-not-found")) {
        setErrorMessage("No account found with this email. Create the user in Firebase Console.");
      } else if (msg.includes("auth/too-many-requests")) {
        setErrorMessage("Access temporarily blocked due to multiple failed login attempts. Try again later.");
      } else {
        setErrorMessage(msg);
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-950 flex flex-col justify-center items-center p-4 relative overflow-hidden">
      {/* Background Decorative Gradients */}
      <div className="absolute top-1/4 -left-32 w-96 h-96 bg-zenvora-600/10 rounded-full blur-3xl pointer-events-none" />
      <div className="absolute bottom-1/4 -right-32 w-96 h-96 bg-zenvora-cyan/10 rounded-full blur-3xl pointer-events-none" />

      <div className="w-full max-w-md z-10">
        {/* Brand Header */}
        <div className="text-center mb-8">
          <div className="w-12 h-12 rounded-2xl bg-gradient-to-tr from-zenvora-600 to-zenvora-cyan flex items-center justify-center text-white shadow-xl shadow-blue-500/20 mx-auto mb-4">
            <Layers className="w-6 h-6" />
          </div>
          <h1 className="text-2xl font-bold tracking-tight text-white">ZENVORA</h1>
          <p className="text-xs font-semibold text-zenvora-cyan uppercase tracking-widest mt-0.5">
            Administration Console
          </p>
        </div>

        {/* Login Card */}
        <div className="bg-slate-900/80 backdrop-blur-xl border border-slate-800 rounded-2xl p-6 sm:p-8 shadow-2xl shadow-black/40">
          <div className="mb-6">
            <h2 className="text-base font-semibold text-slate-100">Administrator Sign In</h2>
            <p className="text-xs text-slate-400 mt-1">
              Authenticate with your Firebase administrator account to view app telemetry.
            </p>
          </div>

          {(errorMessage || authError) && (
            <div className="mb-5 p-3 rounded-xl bg-red-500/10 border border-red-500/20 flex items-start gap-2.5 text-xs text-red-300">
              <AlertCircle className="w-4 h-4 text-red-400 shrink-0 mt-0.5" />
              <span>{errorMessage || authError}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1.5">
                Administrator Email
              </label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="admin@zenvora.app"
                required
                className="w-full px-3.5 py-2.5 bg-slate-950/80 border border-slate-800 rounded-lg text-sm text-slate-100 placeholder:text-slate-600 focus:outline-none focus:border-zenvora-500 focus:ring-1 focus:ring-zenvora-500 transition-colors"
              />
            </div>

            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label className="block text-xs font-medium text-slate-300">Password</label>
              </div>
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••••••"
                required
                className="w-full px-3.5 py-2.5 bg-slate-950/80 border border-slate-800 rounded-lg text-sm text-slate-100 placeholder:text-slate-600 focus:outline-none focus:border-zenvora-500 focus:ring-1 focus:ring-zenvora-500 transition-colors"
              />
            </div>

            <Button
              type="submit"
              variant="primary"
              size="lg"
              loading={isSubmitting}
              className="w-full mt-2"
              icon={<ArrowRight className="w-4 h-4 ml-1" />}
            >
              Sign In to Console
            </Button>
          </form>

          <div className="mt-6 pt-5 border-t border-slate-800/80 flex items-center justify-between text-[11px] text-slate-400">
            <span className="flex items-center gap-1.5 text-emerald-400">
              <ShieldCheck className="w-3.5 h-3.5" />
              Server-Verified Session
            </span>
            <span className="flex items-center gap-1">
              <Lock className="w-3 h-3 text-slate-400" />
              Zero User File Access
            </span>
          </div>
        </div>

        {/* Security Notice */}
        <p className="text-center text-[11px] text-slate-400 mt-6 leading-relaxed max-w-sm mx-auto">
          Access is strictly restricted to authorized emails in the Zenvora system allowlist.
          All login attempts and API access are logged.
        </p>
      </div>
    </div>
  );
}
