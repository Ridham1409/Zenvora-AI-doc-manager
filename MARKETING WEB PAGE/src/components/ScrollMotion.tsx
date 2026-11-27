import React, { useRef } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { useGSAP } from '@gsap/react';
import { FileCheck2, Lock, ScanLine, ShieldCheck } from 'lucide-react';

gsap.registerPlugin(ScrollTrigger, useGSAP);

/**
 * Top-edge compositor scroll progress rail driven by GSAP ScrollTrigger.
 */
export const ScrollProgressRail: React.FC = () => {
  const barRef = useRef<HTMLDivElement>(null);

  useGSAP(
    () => {
      const bar = barRef.current;
      if (!bar) return;

      gsap.set(bar, { scaleX: 0, transformOrigin: 'left center' });
      gsap.to(bar, {
        scaleX: 1,
        ease: 'none',
        scrollTrigger: {
          trigger: document.documentElement,
          start: 'top top',
          end: 'bottom bottom',
          scrub: true,
        },
      });
    },
    { scope: barRef }
  );

  return (
    <div
      aria-hidden="true"
      className="pointer-events-none fixed inset-x-0 top-0 z-[60] h-[3px] bg-transparent"
    >
      <div
        ref={barRef}
        className="h-full w-full bg-gradient-to-r from-[#2D5FD8] via-[#4FC3F0] to-[#22C7A9]"
      />
    </div>
  );
};

/**
 * Text After Scrolling: masked vertical slide-up reveal when the headline scrolls into view.
 */
export const MaskedTextReveal: React.FC<{
  children: React.ReactNode;
  className?: string;
  delay?: number;
}> = ({ children, className = '', delay = 0 }) => {
  const wrapRef = useRef<HTMLDivElement>(null);
  const innerRef = useRef<HTMLDivElement>(null);

  useGSAP(
    () => {
      const wrap = wrapRef.current;
      const inner = innerRef.current;
      if (!wrap || !inner) return;

      gsap.fromTo(
        inner,
        { yPercent: 105, autoAlpha: 0 },
        {
          yPercent: 0,
          autoAlpha: 1,
          duration: 0.8,
          delay,
          ease: 'power4.out',
          clearProps: 'transform,opacity,visibility',
          scrollTrigger: {
            trigger: wrap,
            start: 'top 86%',
            once: true,
          },
        }
      );
    },
    { scope: wrapRef }
  );

  return (
    <div ref={wrapRef} className={`overflow-hidden ${className}`}>
      <div ref={innerRef}>{children}</div>
    </div>
  );
};

interface ScrubWordToken {
  text: string;
  accent?: boolean;
}

const STATEMENT_TOKENS: ScrubWordToken[] = [
  { text: 'Your' },
  { text: 'Aadhaar,' },
  { text: 'PAN,' },
  { text: 'marksheets,' },
  { text: 'and' },
  { text: 'family' },
  { text: 'IDs' },
  { text: 'stay' },
  { text: 'inside', accent: true },
  { text: 'your', accent: true },
  { text: 'Android', accent: true },
  { text: 'phone.', accent: true },
  { text: 'Every' },
  { text: 'OCR' },
  { text: 'search,' },
  { text: 'KB' },
  { text: 'resize,' },
  { text: 'and' },
  { text: 'Zen' },
  { text: 'AI' },
  { text: 'answer' },
  { text: 'runs' },
  { text: 'with' },
  { text: 'zero', accent: true },
  { text: 'cloud', accent: true },
  { text: 'uploads.', accent: true },
];

/**
 * Text On Scrolling + Motion Graphics:
 * Words illuminate sequentially tied directly to scroll position (scrub: 0.6),
 * alongside scroll-drawn SVG privacy circuit graphics.
 */
export const ScrollScrubStatement: React.FC = () => {
  const sectionRef = useRef<HTMLElement>(null);

  useGSAP(
    () => {
      const root = sectionRef.current;
      if (!root) return;

      const words = root.querySelectorAll<HTMLElement>('.scrub-word');
      const circuitPaths = root.querySelectorAll<SVGPathElement>('.scrub-circuit-path');
      const scanMeter = root.querySelector<HTMLElement>('.scrub-meter-fill');
      const motionBadges = root.querySelectorAll<HTMLElement>('.scrub-milestone');

      circuitPaths.forEach((path) => {
        const length = path.getTotalLength();
        gsap.set(path, {
          strokeDasharray: length,
          strokeDashoffset: length,
        });
      });

      gsap.set(words, { opacity: 0.22, y: 6 });
      if (scanMeter) {
        gsap.set(scanMeter, { scaleX: 0.08, transformOrigin: 'left center' });
      }
      gsap.set(motionBadges, { autoAlpha: 0.4, scale: 0.96 });

      const tl = gsap.timeline({
        scrollTrigger: {
          trigger: root,
          start: 'top 76%',
          end: 'bottom 52%',
          scrub: 0.65,
        },
      });

      tl.to(
        words,
        {
          opacity: 1,
          y: 0,
          stagger: 0.06,
          ease: 'power2.out',
          duration: 0.5,
        },
        0
      );

      tl.to(
        circuitPaths,
        {
          strokeDashoffset: 0,
          stagger: 0.12,
          ease: 'none',
          duration: 1.4,
        },
        0
      );

      if (scanMeter) {
        tl.to(
          scanMeter,
          {
            scaleX: 1,
            ease: 'none',
            duration: 1.4,
          },
          0
        );
      }

      tl.to(
        motionBadges,
        {
          autoAlpha: 1,
          scale: 1,
          stagger: 0.25,
          ease: 'power2.out',
          duration: 0.5,
        },
        0.1
      );
    },
    { scope: sectionRef }
  );

  return (
    <section
      ref={sectionRef}
      aria-label="On-device privacy manifesto"
      className="relative overflow-hidden px-4 py-14 sm:px-6 lg:px-8 lg:py-24"
    >
      <div className="mx-auto max-w-[1160px] rounded-[32px] border border-[#DCE6FF] bg-[#F6F8FC] px-6 py-10 shadow-[0_20px_60px_rgba(45,95,216,0.06)] sm:px-10 lg:px-14 lg:py-16">
        <div className="grid grid-cols-1 items-center gap-10 lg:grid-cols-12">
          {/* Left: Word-by-Word Scroll-Scrubbed Typography ("Text On Scrolling") */}
          <div className="lg:col-span-8">
            <div className="inline-flex items-center gap-2 rounded-full border border-[#DCE6FF] bg-white px-3.5 py-1.5 text-xs font-bold text-[#2D5FD8]">
              <Lock className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Local Hardware Pipeline</span>
            </div>

            <p className="mt-6 font-[var(--font-display)] text-[clamp(24px,3.2vw,38px)] font-extrabold leading-[1.24] tracking-[-0.025em]">
              {STATEMENT_TOKENS.map((tok, index) => (
                <span
                  key={`${tok.text}-${index}`}
                  className={`scrub-word inline-block mr-[0.28em] transition-colors ${
                    tok.accent ? 'text-[#2D5FD8]' : 'text-[#0B1B3F]'
                  }`}
                >
                  {tok.text}
                </span>
              ))}
            </p>

            {/* Scrubbed Progress Bar Indicator */}
            <div className="mt-8 max-w-md">
              <div className="flex items-center justify-between text-[11px] font-bold text-[#5B6784]">
                <span>Local execution trace</span>
                <span className="font-mono text-[#2D5FD8]">0 KB SENT</span>
              </div>
              <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-[#E2E7FF]">
                <div className="scrub-meter-fill h-full w-full rounded-full bg-gradient-to-r from-[#2D5FD8] via-[#4FC3F0] to-[#10B981]" />
              </div>
            </div>
          </div>

          {/* Right: Scroll-Driven SVG Motion Graphics */}
          <div className="relative flex flex-col gap-3 lg:col-span-4">
            <svg
              viewBox="0 0 320 220"
              fill="none"
              aria-hidden="true"
              className="pointer-events-none absolute -inset-2 h-full w-full opacity-90"
            >
              <path
                className="scrub-circuit-path"
                d="M 28 38 C 120 38, 120 110, 290 110"
                stroke="#2D5FD8"
                strokeOpacity="0.28"
                strokeWidth="2.5"
                strokeLinecap="round"
              />
              <path
                className="scrub-circuit-path"
                d="M 28 182 C 120 182, 120 110, 290 110"
                stroke="#4FC3F0"
                strokeOpacity="0.45"
                strokeWidth="2.5"
                strokeLinecap="round"
              />
            </svg>

            <div className="scrub-milestone relative z-10 flex items-center gap-3 rounded-2xl border border-[#DCE6FF] bg-white p-4 shadow-[0_10px_26px_rgba(45,95,216,0.08)]">
              <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#EEF4FF] text-[#2D5FD8]">
                <ScanLine className="h-5 w-5" aria-hidden="true" />
              </span>
              <div>
                <p className="text-xs font-extrabold text-[#0B1B3F]">1. On-Device OCR Index</p>
                <p className="text-[11px] text-[#5B6784]">Extracts ID headings locally</p>
              </div>
            </div>

            <div className="scrub-milestone relative z-10 flex items-center gap-3 rounded-2xl border border-[#DCE6FF] bg-white p-4 shadow-[0_10px_26px_rgba(45,95,216,0.08)]">
              <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#ECFDF5] text-[#10B981]">
                <FileCheck2 className="h-5 w-5" aria-hidden="true" />
              </span>
              <div>
                <p className="text-xs font-extrabold text-[#0B1B3F]">2. Exact-KB Compression</p>
                <p className="text-[11px] text-[#5B6784]">Resizes photos without server upload</p>
              </div>
            </div>

            <div className="scrub-milestone relative z-10 flex items-center gap-3 rounded-2xl border border-[#DCE6FF] bg-white p-4 shadow-[0_10px_26px_rgba(45,95,216,0.08)]">
              <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#F0F9FF] text-[#0284C7]">
                <ShieldCheck className="h-5 w-5" aria-hidden="true" />
              </span>
              <div>
                <p className="text-xs font-extrabold text-[#0B1B3F]">3. Biometric &amp; Master PIN</p>
                <p className="text-[11px] text-[#5B6784]">Hardware-sealed family folders</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};

/**
 * Dual opposing scroll-velocity typographic ribbons ("Text On Scrolling").
 * Drives horizontal shift strictly via GSAP transform xPercent scrubbed to scroll.
 */
export const KineticVelocityTrack: React.FC = () => {
  const containerRef = useRef<HTMLDivElement>(null);

  useGSAP(
    () => {
      const el = containerRef.current;
      if (!el) return;

      const rowA = el.querySelector('.kinetic-row-a');
      const rowB = el.querySelector('.kinetic-row-b');
      if (!rowA || !rowB) return;

      gsap.fromTo(
        rowA,
        { xPercent: -8 },
        {
          xPercent: -26,
          ease: 'none',
          scrollTrigger: {
            trigger: el,
            start: 'top bottom',
            end: 'bottom top',
            scrub: 1,
          },
        }
      );

      gsap.fromTo(
        rowB,
        { xPercent: -26 },
        {
          xPercent: -8,
          ease: 'none',
          scrollTrigger: {
            trigger: el,
            start: 'top bottom',
            end: 'bottom top',
            scrub: 1,
          },
        }
      );
    },
    { scope: containerRef }
  );

  const baseTagsA = [
    'Aadhaar & PAN Vault',
    'Smart Auto-Filing',
    'Offline PDF Compressor',
    '20 KB Signature Resize',
    'Multi-Page Camera Scanner',
    'Family Sub-Folders',
  ];

  const baseTagsB = [
    'Zen AI in Gujarati',
    'Zen AI in Hindi',
    '18ms Local Search',
    '6-Digit Master PIN',
    'Watermark & Sign PDF',
    'Expiry Reminder Alarms',
  ];

  const fullTagsA = [...baseTagsA, ...baseTagsA, ...baseTagsA, ...baseTagsA];
  const fullTagsB = [...baseTagsB, ...baseTagsB, ...baseTagsB, ...baseTagsB];

  return (
    <div className="px-4 py-4 sm:px-6 lg:px-8">
      <div
        ref={containerRef}
        aria-label="Scroll-driven feature highlights"
        className="relative mx-auto max-w-[1200px] overflow-hidden rounded-[28px] border border-[#E6EEFF] bg-[#F8FAFF] py-5 select-none shadow-xs"
      >
        {/* Soft edge gradient fades */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-y-0 left-0 z-10 w-20 bg-gradient-to-r from-[#F8FAFF] to-transparent sm:w-28"
        />
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-y-0 right-0 z-10 w-20 bg-gradient-to-l from-[#F8FAFF] to-transparent sm:w-28"
        />

        <div className="flex flex-col items-center justify-center overflow-hidden">
          <div className="kinetic-row-a flex w-max items-center gap-3 whitespace-nowrap">
            {fullTagsA.map((tag, i) => (
              <span
                key={`a-${i}`}
                className="inline-flex items-center gap-2 rounded-full border border-[#DCE6FF] bg-white px-4 py-1.5 text-xs font-bold text-[#0B1B3F] shadow-xs"
              >
                <span className="h-1.5 w-1.5 rounded-full bg-[#2D5FD8]" aria-hidden="true" />
                {tag}
              </span>
            ))}
          </div>

          <div className="kinetic-row-b mt-2.5 flex w-max items-center gap-3 whitespace-nowrap">
            {fullTagsB.map((tag, i) => (
              <span
                key={`b-${i}`}
                className="inline-flex items-center gap-2 rounded-full border border-[#E6EEFF] bg-[#EEF4FF] px-4 py-1.5 text-xs font-bold text-[#1D4ED8]"
              >
                <span className="h-1.5 w-1.5 rounded-full bg-[#22C7A9]" aria-hidden="true" />
                {tag}
              </span>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
