"use client";

import React, { useEffect } from "react";
import { useRouter, usePathname } from "next/navigation";
import { useAuth } from "../../lib/auth/auth-context";
import { ShieldAlert, Loader2 } from "lucide-react";
import { Button } from "../ui/Button";

export function AuthGuard({ children }: { children: React.ReactNode }) {
  const { user, isAuthorizedAdmin, loading, authError, signOut } = useAuth();
  const router = useRouter();
  const pathname = usePathname();

  useEffect(() => {
    if (!loading && !user && pathname !== "/login") {
      router.replace("/login");
    }
  }, [loading, user, pathname, router]);

  if (loading) {
    return (
      <div className="min-h-screen bg-slate-950 flex flex-col items-center justify-center p-4">
        <div className="flex items-center gap-3 text-slate-300">
          <Loader2 className="w-6 h-6 animate-spin text-zenvora-cyan" />
          <span className="text-sm font-medium">Verifying Administrator Session...</span>
        </div>
      </div>
    );
  }

  if (!user && pathname !== "/login") {
    return null;
  }

  // User is logged into Firebase, but their email is NOT in the admin allowlist
  if (user && !isAuthorizedAdmin && authError) {
    return (
      <div className="min-h-screen bg-slate-950 flex flex-col items-center justify-center p-4">
        <div className="max-w-md w-full bg-slate-900 border border-red-500/30 rounded-2xl p-6 text-center space-y-4">
          <div className="w-12 h-12 rounded-full bg-red-500/10 border border-red-500/20 text-red-400 flex items-center justify-center mx-auto">
            <ShieldAlert className="w-6 h-6" />
          </div>
          <div>
            <h2 className="text-lg font-semibold text-slate-100">Access Restricted</h2>
            <p className="text-xs text-slate-400 mt-1">
              Your account (<span className="text-amber-300 font-mono">{user.email}</span>) does not have
              administrator permissions for Zenvora.
            </p>
          </div>
          <div className="bg-slate-950 p-3 rounded-lg border border-slate-800 text-left">
            <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider block mb-1">
              Reason
            </span>
            <p className="text-xs text-red-300 font-mono">{authError}</p>
          </div>
          <p className="text-[11px] text-slate-400">
            To gain access, ask the project owner to add your email to the <code className="text-slate-300">ADMIN_EMAILS</code> environment variable.
          </p>
          <div className="pt-2">
            <Button variant="outline" size="sm" onClick={() => signOut()}>
              Sign Out & Try Another Account
            </Button>
          </div>
        </div>
      </div>
    );
  }

  return <>{children}</>;
}
