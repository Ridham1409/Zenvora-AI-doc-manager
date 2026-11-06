"use client";

import React, { useState } from "react";
import { Sidebar } from "./Sidebar";
import { Header } from "./Header";
import { AuthGuard } from "../auth/AuthGuard";
import { AdminAiCopilotModal } from "../copilot/AdminAiCopilotModal";

interface DashboardLayoutProps {
  title?: string;
  subtitle?: string;
  actions?: React.ReactNode;
  children: React.ReactNode;
}

export function DashboardLayout({ title = "Zenvora Command Center", subtitle, actions, children }: DashboardLayoutProps) {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  return (
    <AuthGuard>
      <div className="min-h-screen bg-slate-950 text-slate-100 flex">
        <Sidebar isOpen={mobileMenuOpen} onClose={() => setMobileMenuOpen(false)} />

        <div className="flex-1 lg:pl-64 flex flex-col min-w-0">
          <Header
            title={title}
            subtitle={subtitle}
            onOpenMobileMenu={() => setMobileMenuOpen(true)}
            actions={actions}
          />
          <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto space-y-6">
            {children}
          </main>
          <AdminAiCopilotModal />
        </div>
      </div>
    </AuthGuard>
  );
}
