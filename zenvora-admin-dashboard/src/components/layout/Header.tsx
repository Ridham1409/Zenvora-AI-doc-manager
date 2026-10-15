"use client";

import React from "react";
import { Menu, ShieldCheck, Cpu } from "lucide-react";
import { Badge } from "../ui/Badge";
import { ZENVORA_PROJECT_ID } from "../../lib/firebase/config";

interface HeaderProps {
  title: string;
  subtitle?: string;
  onOpenMobileMenu: () => void;
  actions?: React.ReactNode;
}

export function Header({ title, subtitle, onOpenMobileMenu, actions }: HeaderProps) {
  return (
    <header className="h-16 border-b border-slate-800 bg-slate-950/70 backdrop-blur-md sticky top-0 z-30 flex items-center justify-between px-4 sm:px-6">
      <div className="flex items-center gap-3">
        <button
          onClick={onOpenMobileMenu}
          className="lg:hidden p-2 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors"
          aria-label="Toggle Navigation Menu"
        >
          <Menu className="w-5 h-5" />
        </button>
        <div>
          <h1 className="text-sm sm:text-base font-semibold text-slate-100 flex items-center gap-2">
            {title}
          </h1>
          {subtitle && <p className="text-xs text-slate-400 hidden sm:block">{subtitle}</p>}
        </div>
      </div>

      <div className="flex items-center gap-2.5 sm:gap-3">
        {/* Environment & Privacy Indicators */}
        <div className="hidden md:flex items-center gap-2">
          <Badge variant="connected" dot>
            <ShieldCheck className="w-3 h-3 text-emerald-400 mr-0.5" />
            Zero-Document Sandbox
          </Badge>
          <Badge variant="neutral" dot={false} className="font-mono text-[11px]">
            <Cpu className="w-3 h-3 text-slate-400 mr-1" />
            {ZENVORA_PROJECT_ID}
          </Badge>
        </div>

        {actions && <div className="flex items-center gap-2">{actions}</div>}
      </div>
    </header>
  );
}
