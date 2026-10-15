import React from "react";
import { Card, CardContent } from "./Card";
import { Badge, BadgeVariant } from "./Badge";
import { clsx } from "clsx";

interface MetricCardProps {
  title: string;
  value: string | number;
  subtitle?: string;
  badgeText?: string;
  badgeVariant?: BadgeVariant;
  icon?: React.ReactNode;
  trend?: {
    value: string;
    isPositive: boolean;
  };
}

export function MetricCard({
  title,
  value,
  subtitle,
  badgeText,
  badgeVariant = "info",
  icon,
  trend,
}: MetricCardProps) {
  return (
    <Card glass className="hover:border-slate-700/80 transition-all">
      <CardContent className="p-5">
        <div className="flex items-start justify-between">
          <div>
            <p className="text-xs font-medium text-slate-400">{title}</p>
            <h4 className="text-2xl font-bold text-slate-100 mt-1.5 tracking-tight">{value}</h4>
          </div>
          {icon && (
            <div className="p-2.5 rounded-lg bg-slate-800/80 border border-slate-700/60 text-zenvora-cyan">
              {icon}
            </div>
          )}
        </div>

        <div className="flex items-center justify-between mt-3.5 pt-3 border-t border-slate-800/60 text-xs">
          {subtitle && <span className="text-slate-400 text-[11px]">{subtitle}</span>}
          {trend && (
            <span
              className={clsx(
                "font-medium inline-flex items-center gap-0.5 text-[11px]",
                trend.isPositive ? "text-emerald-400" : "text-amber-400"
              )}
            >
              {trend.isPositive ? "↑" : "↓"} {trend.value}
            </span>
          )}
          {badgeText && (
            <Badge variant={badgeVariant} dot={false} className="ml-auto text-[10px] py-0 px-2">
              {badgeText}
            </Badge>
          )}
        </div>
      </CardContent>
    </Card>
  );
}
