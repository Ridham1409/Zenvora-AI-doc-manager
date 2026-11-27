"use client";

import React from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  LayoutDashboard,
  Users,
  BarChart3,
  Flame,
  Zap,
  DollarSign,
  ShieldCheck,
  Bell,
  LogOut,
  ExternalLink,
  Lock,
  Layers,
  X,
  Sparkles,
} from "lucide-react";
import { clsx } from "clsx";
import { useAuth } from "../../lib/auth/auth-context";

interface SidebarProps {
  isOpen: boolean;
  onClose: () => void;
}

const NAV_ITEMS = [
  { label: "Command Center", href: "/", icon: LayoutDashboard },
  { label: "Zen AI Copilot", href: "/copilot", icon: Sparkles },
  { label: "Users Directory", href: "/users", icon: Users },
  { label: "Expiry Reminders", href: "/reminders", icon: Bell },
  { label: "Push Notifications", href: "/notifications", icon: Zap },
  { label: "AdMob Remote Ads", href: "/admob", icon: DollarSign },
  { label: "Security & Privacy", href: "/security", icon: ShieldCheck },
];

export function Sidebar({ isOpen, onClose }: SidebarProps) {
  const pathname = usePathname();
  const { user, adminUser, signOut } = useAuth();

  return (
    <>
      {/* Mobile Backdrop */}
      {isOpen && (
        <div
          className="fixed inset-0 z-40 bg-black/60 backdrop-blur-sm lg:hidden transition-opacity"
          onClick={onClose}
        />
      )}

      {/* Sidebar Container */}
      <aside
        className={clsx(
          "fixed top-0 bottom-0 left-0 z-50 w-64 bg-slate-950 border-r border-slate-800 flex flex-col transition-transform duration-200 ease-in-out lg:translate-x-0",
          isOpen ? "translate-x-0" : "-translate-x-full"
        )}
      >
        {/* Brand Header */}
        <div className="h-16 px-5 border-b border-slate-800/80 flex items-center justify-between">
          <Link href="/" className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-gradient-to-tr from-zenvora-600 to-zenvora-cyan flex items-center justify-center text-white shadow-md shadow-blue-500/20">
              <Layers className="w-4 h-4" />
            </div>
            <div>
              <span className="font-bold text-sm tracking-tight text-white block">ZENVORA</span>
              <span className="text-[10px] font-medium text-zenvora-cyan block -mt-1 tracking-wider uppercase">
                Admin Console
              </span>
            </div>
          </Link>
          <button
            onClick={onClose}
            className="lg:hidden p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Navigation Links */}
        <div className="flex-1 py-4 px-3 space-y-1 overflow-y-auto">
          <div className="px-3 pb-2">
            <span className="text-[10px] font-semibold text-slate-400 uppercase tracking-wider">
              Management Modules
            </span>
          </div>

          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive = pathname === item.href;
            return (
              <Link
                key={item.href}
                href={item.href}
                onClick={() => onClose()}
                className={clsx(
                  "flex items-center gap-3 px-3 py-2 rounded-lg text-xs font-medium transition-colors",
                  isActive
                    ? "bg-gradient-to-r from-zenvora-600/20 to-zenvora-cyan/10 text-white border border-zenvora-500/30"
                    : "text-slate-400 hover:text-slate-100 hover:bg-slate-900"
                )}
              >
                <Icon
                  className={clsx(
                    "w-4 h-4",
                    isActive ? "text-zenvora-cyan" : "text-slate-400 group-hover:text-slate-300"
                  )}
                />
                <span>{item.label}</span>
              </Link>
            );
          })}

          <div className="pt-6 px-3 pb-2">
            <span className="text-[10px] font-semibold text-slate-400 uppercase tracking-wider">
              External Consoles
            </span>
          </div>

          <a
            href="https://console.firebase.google.com/project/zenvora-ai-document-manager"
            target="_blank"
            rel="noopener noreferrer"
            className="flex items-center justify-between px-3 py-2 rounded-lg text-xs font-medium text-slate-400 hover:text-slate-200 hover:bg-slate-900 transition-colors"
          >
            <span className="flex items-center gap-3">
              <Flame className="w-4 h-4 text-amber-400" />
              Firebase Console
            </span>
            <ExternalLink className="w-3 h-3 text-slate-500" />
          </a>

          <a
            href="https://apps.admob.com/v2/home"
            target="_blank"
            rel="noopener noreferrer"
            className="flex items-center justify-between px-3 py-2 rounded-lg text-xs font-medium text-slate-400 hover:text-slate-200 hover:bg-slate-900 transition-colors"
          >
            <span className="flex items-center gap-3">
              <DollarSign className="w-4 h-4 text-emerald-400" />
              AdMob Portal
            </span>
            <ExternalLink className="w-3 h-3 text-slate-500" />
          </a>
        </div>

        {/* Privacy & Safe Architecture Badge */}
        <div className="px-3 py-2.5 mx-3 mb-3 rounded-lg bg-slate-900/60 border border-slate-800 text-[11px] text-slate-400">
          <div className="flex items-center gap-1.5 text-emerald-400 font-medium mb-1">
            <Lock className="w-3 h-3" />
            <span>Zero Document Ingestion</span>
          </div>
          <p className="text-[10px] text-slate-400 leading-snug">
            Dashboard is isolated to telemetry. User files and OCR text are strictly local-first.
          </p>
        </div>

        {/* User Profile & Sign Out */}
        <div className="p-3 border-t border-slate-800/80 bg-slate-950/80">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2.5 overflow-hidden">
              <div className="w-8 h-8 rounded-full bg-slate-800 border border-slate-700 flex items-center justify-center text-xs font-semibold text-slate-200 shrink-0">
                {(user?.email?.[0] || "A").toUpperCase()}
              </div>
              <div className="truncate">
                <span className="text-xs font-medium text-slate-200 block truncate">
                  {user?.email || "System Admin"}
                </span>
                <span className="text-[10px] text-emerald-400 block font-mono">
                  {adminUser?.isAdmin ? "Verified Admin" : "Active Session"}
                </span>
              </div>
            </div>
            <button
              onClick={() => signOut()}
              title="Sign Out"
              className="p-1.5 rounded-lg text-slate-400 hover:text-red-400 hover:bg-slate-900 transition-colors"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>
        </div>
      </aside>
    </>
  );
}
