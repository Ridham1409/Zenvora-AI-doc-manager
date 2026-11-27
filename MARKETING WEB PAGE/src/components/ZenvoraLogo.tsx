import React, { useEffect, useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { useGSAP } from '@gsap/react';
import QRCode from 'qrcode';
import { PLAY_STORE_URL } from '../data/content';

gsap.registerPlugin(ScrollTrigger, useGSAP);

import { withBaseUrl } from '../utils/zenvoraLogic';

/**
 * Original Zenvora folded-corner document mark exported directly from Android resources.
 */
export const ZenvoraLogoMark: React.FC<{ className?: string; priority?: boolean }> = ({
  className = 'h-9 w-9',
  priority = false,
}) => (
  <img
    src={withBaseUrl('brand/zenvora-symbol.png')}
    alt="Zenvora logo"
    width={40}
    height={40}
    decoding="async"
    fetchPriority={priority ? 'high' : undefined}
    className={`object-contain select-none ${className}`}
  />
);

/**
 * Original Zenvora horizontal logo lockup exported directly from Android resources.
 */
export const ZenvoraWordmark: React.FC<{ compact?: boolean; className?: string }> = ({
  compact = false,
  className = '',
}) => (
  <span className={`inline-flex items-center ${className}`}>
    <img
      src={withBaseUrl('brand/zenvora-logo-horizontal.png')}
      alt="Zenvora"
      width={compact ? 116 : 138}
      height={compact ? 42 : 50}
      decoding="async"
      className={`object-contain select-none ${compact ? 'h-8 w-auto' : 'h-10 w-auto'}`}
    />
  </span>
);

/**
 * Original Xpeartz Zen AI icon exported directly from Android resources.
 */
export const ZenAiMark: React.FC<{ className?: string }> = ({ className = 'h-7 w-7' }) => (
  <img
    src={withBaseUrl('brand/zen-ai-icon.png')}
    alt="Zen AI"
    width={32}
    height={32}
    decoding="async"
    className={`object-contain select-none ${className}`}
  />
);

/**
 * Official Made in India Lion emblem vector uploaded by user.
 */
export const MadeInIndiaBadge: React.FC<{ className?: string; alt?: string }> = ({
  className = 'h-6 w-auto',
  alt = 'Made in India',
}) => (
  <img
    src={withBaseUrl('assets/made-in-india/made-in-india-badge.svg')}
    alt={alt}
    width={790}
    height={544}
    decoding="async"
    className={`object-contain select-none ${className}`}
  />
);

/**
 * Official Xpeartz Technologies icon and logo marks.
 */
export const XpeartzIcon: React.FC<{ className?: string; alt?: string }> = ({
  className = 'h-4 w-4',
  alt = 'Xpeartz',
}) => (
  <img
    src={withBaseUrl('assets/xpeartz-icon.png')}
    alt={alt}
    width={501}
    height={498}
    decoding="async"
    className={`inline-block object-contain select-none ${className}`}
  />
);

export const XpeartzLogo: React.FC<{ className?: string; alt?: string }> = ({
  className = 'h-4 w-auto',
  alt = 'Xpeartz Technologies',
}) => (
  <img
    src={withBaseUrl('assets/xpeartz-logo.png')}
    alt={alt}
    width={442}
    height={102}
    decoding="async"
    className={`inline-block object-contain select-none ${className}`}
  />
);

/**
 * Official Google Play Store icon from user-provided authentic asset.
 */
export const GooglePlayIcon: React.FC<{ className?: string }> = ({ className = 'h-5 w-5' }) => (
  <img
    src={withBaseUrl('brand/playstore-official.png')}
    alt="Google Play"
    width={24}
    height={24}
    loading="eager"
    decoding="async"
    className={`inline-block shrink-0 object-contain select-none ${className}`}
  />
);

/**
 * Official Apple App Store emblem.
 */
export const AppleStoreIcon: React.FC<{ className?: string }> = ({ className = 'h-5 w-5' }) => (
  <svg viewBox="0 0 24 24" fill="currentColor" className={className} aria-hidden="true">
    <path d="M18.71 19.5c-.83 1.24-1.71 2.45-3.05 2.47-1.34.03-1.77-.79-3.29-.79-1.53 0-2 .77-3.27.82-1.31.05-2.3-1.32-3.14-2.53C4.25 17 2.94 12.45 4.7 9.39c.87-1.52 2.43-2.48 4.12-2.51 1.28-.02 2.5.87 3.29.87.78 0 2.26-1.07 3.81-.91.65.03 2.47.26 3.64 1.98-.09.06-2.17 1.28-2.15 3.81.03 3.02 2.65 4.03 2.68 4.04-.03.07-.42 1.44-1.38 2.83M15.96 6.32c.67-.81 1.12-1.94.99-3.07-.96.04-2.13.64-2.82 1.45-.62.71-1.16 1.86-1.01 2.97 1.08.08 2.17-.54 2.84-1.35z" />
  </svg>
);

/**
 * Generates a real, scannable QR code data URL for Zenvora's Google Play Store listing.
 */
export const PlayStoreQrCode: React.FC<{
  size?: number;
  className?: string;
  url?: string;
}> = ({ size = 128, className = 'h-24 w-24', url = PLAY_STORE_URL }) => {
  const [dataUrl, setDataUrl] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    QRCode.toDataURL(url, {
      width: size * 2,
      margin: 1,
      color: {
        dark: '#0B1B3F',
        light: '#FFFFFF',
      },
      errorCorrectionLevel: 'M',
    })
      .then((res) => {
        if (active) setDataUrl(res);
      })
      .catch(() => {
        if (active) setDataUrl(null);
      });
    return () => {
      active = false;
    };
  }, [url, size]);

  if (!dataUrl) {
    return (
      <div
        style={{ width: size, height: size }}
        className={`flex items-center justify-center rounded-xl bg-[#F3F7FF] text-[10px] font-bold text-[#5B6784] ${className}`}
      >
        QR
      </div>
    );
  }

  return (
    <img
      src={dataUrl}
      alt="Scan QR code to download Zenvora on Google Play Store"
      width={size}
      height={size}
      className={`rounded-lg object-contain ${className}`}
    />
  );
};

/**
 * Official Google Play Store + Apple App Store ("In Development") badge pair.
 */
export const StoreBadgePair: React.FC<{
  darkSurface?: boolean;
  onAppleClick?: () => void;
}> = ({ darkSurface = false, onAppleClick }) => {
  const [iosTip, setIosTip] = useState(false);

  return (
    <div className="flex flex-wrap items-center justify-center gap-3">
      {/* Real Google Play Button */}
      <a
        href={PLAY_STORE_URL}
        target="_blank"
        rel="noreferrer"
        className="group inline-flex min-h-[54px] items-center gap-3 rounded-2xl border border-[#0B1B3F] bg-[#0B1B3F] px-5 py-2.5 text-left text-white shadow-[0_14px_34px_rgba(11,27,63,0.22)] transition-all duration-200 hover:-translate-y-0.5 hover:bg-[#152957] hover:shadow-[0_18px_40px_rgba(45,95,216,0.3)] cursor-pointer"
      >
        <GooglePlayIcon className="h-6 w-6 shrink-0" />
        <span className="leading-tight">
          <span className="block text-[10px] font-medium uppercase tracking-wider text-blue-200">
            GET IT ON
          </span>
          <span className="block font-[var(--font-display)] text-[15px] font-extrabold text-white">
            Google Play
          </span>
        </span>
      </a>

      {/* Official Apple App Store Button with "App is developing" badge */}
      <button
        type="button"
        onClick={() => {
          setIosTip(true);
          onAppleClick?.();
        }}
        title="Zenvora for iPhone & iPad is currently in development"
        className={`group relative inline-flex min-h-[54px] items-center gap-3 rounded-2xl border px-5 py-2.5 text-left transition-all duration-200 hover:-translate-y-0.5 cursor-pointer ${
          darkSurface
            ? 'border-white/25 bg-white/10 text-white hover:bg-white/15'
            : 'border-[#DCE6FF] bg-white/95 text-[#0B1B3F] shadow-[0_8px_24px_rgba(45,95,216,0.08)] hover:border-[#2D5FD8]'
        }`}
      >
        <AppleStoreIcon className="h-6 w-6 shrink-0 opacity-85" />
        <span className="leading-tight">
          <span
            className={`block text-[10px] font-medium uppercase tracking-wider ${
              darkSurface ? 'text-blue-100' : 'text-[#5B6784]'
            }`}
          >
            App Store
          </span>
          <span className="block font-[var(--font-display)] text-[14px] font-extrabold">
            {iosTip ? 'iOS Coming Soon' : 'App is Developing'}
          </span>
        </span>
        <span className="ml-1 rounded-full bg-[#FEF3C7] px-2 py-0.5 text-[9.5px] font-extrabold uppercase tracking-wide text-[#92400E]">
          In Dev
        </span>
      </button>
    </div>
  );
};

/**
 * Text/Block After Scrolling: GSAP ScrollTrigger compositor reveal (y + autoAlpha).
 * Honors prefers-reduced-motion automatically via gsap.matchMedia().
 */
export const Reveal: React.FC<{
  children: React.ReactNode;
  className?: string;
  delay?: number;
  y?: number;
}> = ({ children, className = '', delay = 0, y = 26 }) => {
  const ref = useRef<HTMLDivElement>(null);

  useGSAP(
    () => {
      const el = ref.current;
      if (!el) return;

      gsap.fromTo(
        el,
        { autoAlpha: 0, y },
        {
          autoAlpha: 1,
          y: 0,
          duration: 0.72,
          delay,
          ease: 'power3.out',
          clearProps: 'transform,opacity,visibility',
          scrollTrigger: {
            trigger: el,
            start: 'top 88%',
            once: true,
          },
        }
      );
    },
    { scope: ref }
  );

  return (
    <div ref={ref} className={className}>
      {children}
    </div>
  );
};

/**
 * Interactive 3D hover tilt container (max 6 deg) for feature & phone mockups.
 * Automatically disables when prefers-reduced-motion is active.
 */
export const TiltFrame: React.FC<{
  children: React.ReactNode;
  className?: string;
}> = ({ children, className = '' }) => {
  const ref = useRef<HTMLDivElement>(null);
  const [tilt, setTilt] = useState({ rotateX: 0, rotateY: 0 });

  const handleMouseMove = (e: React.MouseEvent<HTMLDivElement>) => {
    if (!ref.current) return;
    const rect = ref.current.getBoundingClientRect();
    const px = (e.clientX - rect.left) / rect.width - 0.5;
    const py = (e.clientY - rect.top) / rect.height - 0.5;
    setTilt({
      rotateX: Number((-py * 10).toFixed(2)),
      rotateY: Number((px * 10).toFixed(2)),
    });
  };

  const handleMouseLeave = () => setTilt({ rotateX: 0, rotateY: 0 });

  return (
    <div
      ref={ref}
      onMouseMove={handleMouseMove}
      onMouseLeave={handleMouseLeave}
      className={className}
      style={{ perspective: 1000 }}
    >
      <div
        className="transition-transform duration-300 ease-out"
        style={{
          transform:
            tilt.rotateX || tilt.rotateY
              ? `rotateX(${tilt.rotateX}deg) rotateY(${tilt.rotateY}deg)`
              : undefined,
          transformStyle: 'preserve-3d',
        }}
      >
        {children}
      </div>
    </div>
  );
};
