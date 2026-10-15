import React from "react";
import { clsx } from "clsx";

export type BadgeVariant = "connected" | "not_connected" | "warning" | "error" | "info" | "neutral";

export interface BadgeProps extends React.HTMLAttributes<HTMLSpanElement> {
  variant?: BadgeVariant;
  dot?: boolean;
}

export function Badge({ className, variant = "neutral", dot = true, children, ...props }: BadgeProps) {
  const variantStyles: Record<BadgeVariant, { bg: string; text: string; dotColor: string; border: string }> = {
    connected: {
      bg: "bg-emerald-500/10",
      text: "text-emerald-400",
      dotColor: "bg-emerald-400",
      border: "border-emerald-500/20",
    },
    not_connected: {
      bg: "bg-slate-500/10",
      text: "text-slate-400",
      dotColor: "bg-slate-400",
      border: "border-slate-500/20",
    },
    warning: {
      bg: "bg-amber-500/10",
      text: "text-amber-400",
      dotColor: "bg-amber-400",
      border: "border-amber-500/20",
    },
    error: {
      bg: "bg-red-500/10",
      text: "text-red-400",
      dotColor: "bg-red-400",
      border: "border-red-500/20",
    },
    info: {
      bg: "bg-zenvora-500/10",
      text: "text-cyan-400",
      dotColor: "bg-cyan-400",
      border: "border-cyan-500/20",
    },
    neutral: {
      bg: "bg-slate-800",
      text: "text-slate-300",
      dotColor: "bg-slate-400",
      border: "border-slate-700",
    },
  };

  const style = variantStyles[variant];

  return (
    <span
      className={clsx(
        "inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-medium border",
        style.bg,
        style.text,
        style.border,
        className
      )}
      {...props}
    >
      {dot && <span className={clsx("w-1.5 h-1.5 rounded-full animate-pulse", style.dotColor)} />}
      {children}
    </span>
  );
}
