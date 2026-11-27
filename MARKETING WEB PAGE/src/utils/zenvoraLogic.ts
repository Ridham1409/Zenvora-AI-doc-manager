import type { ToolItem, ZenAiDemoItem } from '../data/content';

export type AppRoute = '/' | '/privacy-policy' | '/terms' | '/delete-account';

export function withBaseUrl(assetPath: string): string {
  const base = (import.meta.env.BASE_URL || '/').replace(/\/+$/, '');
  const clean = assetPath.replace(/^\/+/, '');
  return base ? `${base}/${clean}` : `/${clean}`;
}

export function parseRoute(pathname: string): AppRoute {
  const stripped = pathname.replace(/^\/zenvora\/?/, '/');
  const normalized = stripped.replace(/\/+$/, '') || '/';
  if (normalized === '/privacy-policy') return '/privacy-policy';
  if (normalized === '/terms') return '/terms';
  if (normalized === '/delete-account') return '/delete-account';
  return '/';
}

export interface ResizePreviewResult {
  sourceKb: number;
  targetKb: number;
  outputKb: number;
  reductionPercent: number;
  widthPx: number;
  heightPx: number;
  withinLimit: boolean;
  note: string;
}

/**
 * Computes deterministic on-device govt-form photo or signature resize telemetry.
 * Guarantees output never exceeds the requested KB ceiling and never inflates smaller inputs.
 */
export function calculateGovtFormResize(
  mode: 'photo' | 'signature',
  sourceKb: number,
  targetKb: number
): ResizePreviewResult {
  const safeSource = Math.max(8, Math.round(sourceKb));
  const clampedTarget = Math.max(10, Math.min(200, Math.round(targetKb)));
  const dimensions =
    mode === 'photo'
      ? { widthPx: 413, heightPx: 531 } // 3.5cm x 4.5cm @ 300 DPI
      : { widthPx: 300, heightPx: 120 }; // Standard signature strip

  if (safeSource <= clampedTarget) {
    return {
      sourceKb: safeSource,
      targetKb: clampedTarget,
      outputKb: safeSource,
      reductionPercent: 0,
      ...dimensions,
      withinLimit: true,
      note: 'Already within limit: original clarity preserved without inflation.',
    };
  }

  // Aim 2–4% beneath target ceiling for strict Indian govt portal safety margin
  const outputKb = Math.max(8, Math.min(clampedTarget, Math.round(clampedTarget * 0.96)));
  const reductionPercent = Math.round(((safeSource - outputKb) / safeSource) * 1000) / 10;

  return {
    sourceKb: safeSource,
    targetKb: clampedTarget,
    outputKb,
    reductionPercent,
    ...dimensions,
    withinLimit: outputKb <= clampedTarget,
    note: `Exact-KB fit (${outputKb} KB ≤ ${clampedTarget} KB) · Processed on-device`,
  };
}

export function filterTools(
  tools: readonly ToolItem[],
  query: string,
  category: 'All' | ToolItem['category']
): ToolItem[] {
  const clean = query.trim().toLowerCase();
  return tools.filter((tool) => {
    const matchesCategory = category === 'All' || tool.category === category;
    if (!matchesCategory) return false;
    if (!clean) return true;
    return (
      tool.name.toLowerCase().includes(clean) ||
      tool.description.toLowerCase().includes(clean) ||
      tool.category.toLowerCase().includes(clean)
    );
  });
}

export function matchZenAiDemo(
  demos: readonly ZenAiDemoItem[],
  query: string
): ZenAiDemoItem {
  const clean = query.trim().toLowerCase();
  if (clean.includes('10th') || clean.includes('marksheet') || clean.includes('मेरा')) {
    return demos.find((d) => d.id === 'hindi') ?? demos[0];
  }
  if (clean.includes('give me') || clean.includes('english')) {
    return demos.find((d) => d.id === 'english') ?? demos[0];
  }
  return demos[0];
}

export interface DeleteRequestValidation {
  valid: boolean;
  error?: string;
  mailtoHref?: string;
}

export function validateDeleteAccountRequest(
  emailOrPhone: string,
  reason: string,
  contactEmail: string
): DeleteRequestValidation {
  const trimmedContact = emailOrPhone.trim();
  const trimmedReason = reason.trim();

  if (!trimmedContact) {
    return {
      valid: false,
      error: 'Please enter the Google email address or mobile number linked to your Zenvora login.',
    };
  }

  const isEmail = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmedContact);
  const isPhone = /^\+?[0-9\s-]{8,15}$/.test(trimmedContact);
  if (!isEmail && !isPhone) {
    return {
      valid: false,
      error: 'Enter a valid email address or mobile number (e.g. name@example.com or +91 9876543210).',
    };
  }

  if (trimmedReason.length < 8) {
    return {
      valid: false,
      error: 'Please include a short reason or confirmation note (at least 8 characters).',
    };
  }

  const subject = encodeURIComponent(`Zenvora Account Deletion Request - ${trimmedContact}`);
  const body = encodeURIComponent(
    `Hello Xpeartz team,\n\nPlease delete my Zenvora account associated with: ${trimmedContact}\n\nDetails:\n${trimmedReason}\n`
  );

  return {
    valid: true,
    mailtoHref: `mailto:${contactEmail}?subject=${subject}&body=${body}`,
  };
}
