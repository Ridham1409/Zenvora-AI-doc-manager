import React, { useEffect, useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { useGSAP } from '@gsap/react';
import { Maximize2, Smartphone, X } from 'lucide-react';
import { MaskedTextReveal } from './ScrollMotion';
import { Reveal } from './ZenvoraLogo';

gsap.registerPlugin(ScrollTrigger, useGSAP);

import { withBaseUrl } from '../utils/zenvoraLogic';

interface AppScreenItem {
  id: string;
  step: string;
  title: string;
  subtitle: string;
  description: string;
  imageSrc: string;
  caption: string;
}

const APP_SCREENS: AppScreenItem[] = [
  {
    id: 'home-hub',
    step: '01',
    title: 'Home Hub & Smart Filing',
    subtitle: 'Categories & Family Sub-Vaults',
    description:
      'Instant overview of Identity, Finance, Education, and Certificates alongside personal family folders (Dad, Me, Mom). Works 100% offline.',
    imageSrc: withBaseUrl('screens/home-hub.png'),
    caption: 'Zenvora Home Dashboard',
  },
  {
    id: 'zen-ai',
    step: '02',
    title: 'Zen AI On-Device Sheet',
    subtitle: 'Natural Language Document Finder',
    description:
      'Ask questions like "When does my driving license expire?" and get instant extracted dates, file cards, and application checklists locally.',
    imageSrc: withBaseUrl('screens/zen-ai.png'),
    caption: 'Zen AI Material 3 Sheet',
  },
  {
    id: 'smart-scanner',
    step: '03',
    title: 'Smart Document Scanner',
    subtitle: 'Auto-Edge Crop & Clean Doc Filters',
    description:
      'Capture multi-page scans, deskew pages automatically, switch between Clean Doc, B&W, and A4 framing, then save directly as a crisp PDF.',
    imageSrc: withBaseUrl('screens/smart-scanner.png'),
    caption: 'Multi-Page Document Studio',
  },
  {
    id: 'neural-search',
    step: '04',
    title: 'Instant OCR Search',
    subtitle: 'Filename + Extracted Heading Match',
    description:
      'Search inside scans, Aadhaar copies, tax invoices, and RC renewals without remembering cryptic camera filenames.',
    imageSrc: withBaseUrl('screens/neural-search.png'),
    caption: 'Local OCR Search Results',
  },
  {
    id: 'import-hub',
    step: '05',
    title: 'Scan, Import & Batch Foldering',
    subtitle: 'Camera, Single PDF, or Full Folder',
    description:
      'Import existing PDFs, gallery photos, or entire directories into your encrypted local vault in one flow.',
    imageSrc: withBaseUrl('screens/import-hub.png'),
    caption: 'Add Documents Sheet',
  },
  {
    id: 'security-pin',
    step: '06',
    title: 'Master PIN & Biometric Lock',
    subtitle: 'Fingerprint + 6-Digit Folder Vault',
    description:
      'Lock private IDs and family records behind hardware biometrics and a custom 6-digit PIN so nobody else can peek.',
    imageSrc: withBaseUrl('screens/security-pin.png'),
    caption: 'Zenvora Security & PIN',
  },
];

export const AppShowcase: React.FC = () => {
  const sectionRef = useRef<HTMLElement>(null);
  const stageImageRef = useRef<HTMLDivElement>(null);
  const [activeIdx, setActiveIdx] = useState(0);
  const [lightboxOpen, setLightboxOpen] = useState(false);

  const activeScreen = APP_SCREENS[activeIdx];

  // Scroll-synchronized step activation on desktop scroll
  useGSAP(
    () => {
      const root = sectionRef.current;
      if (!root) return;

      const cards = root.querySelectorAll<HTMLElement>('.showcase-step-card');
      const mm = gsap.matchMedia();

      mm.add('(min-width: 1024px)', () => {
        cards.forEach((card, index) => {
          ScrollTrigger.create({
            trigger: card,
            start: 'top 58%',
            end: 'bottom 42%',
            onEnter: () => setActiveIdx(index),
            onEnterBack: () => setActiveIdx(index),
          });
        });
      });
    },
    { scope: sectionRef }
  );

  // Subtle compositor transition whenever the active real screen swaps
  useEffect(() => {
    const el = stageImageRef.current;
    if (!el) return;
    gsap.fromTo(
      el,
      { autoAlpha: 0.35, scale: 0.97, y: 12 },
      { autoAlpha: 1, scale: 1, y: 0, duration: 0.42, ease: 'power3.out', clearProps: 'transform,opacity' }
    );
  }, [activeIdx]);

  // Escape key closes lightbox modal (R-32)
  useEffect(() => {
    if (!lightboxOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setLightboxOpen(false);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [lightboxOpen]);

  return (
    <section
      id="app-showcase"
      ref={sectionRef}
      className="px-4 py-16 sm:px-6 lg:px-8 lg:py-24"
    >
      <div className="mx-auto max-w-[1160px]">
        <div className="mx-auto max-w-2xl text-center">
          <div className="inline-flex items-center gap-2 rounded-full border border-[#DCE6FF] bg-[#F3F7FF] px-3.5 py-1.5 text-xs font-bold text-[#2D5FD8]">
            <Smartphone className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Inside the Real Android App</span>
          </div>

          <MaskedTextReveal className="mt-4">
            <h2 className="text-[clamp(28px,4vw,44px)] font-extrabold leading-[1.1] tracking-[-0.03em] text-[#0B1B3F]">
              Built for real life.{' '}
              <span className="zenvora-gradient-text">Not generic templates.</span>
            </h2>
          </MaskedTextReveal>

          <Reveal delay={0.08}>
            <p className="mt-4 text-base text-[#5B6784]">
              Scroll or select any screen below to inspect the actual Zenvora Android UI, from smart family folders to Zen AI and document scanning.
            </p>
          </Reveal>
        </div>

        <div className="mt-12 grid grid-cols-1 items-start gap-10 lg:grid-cols-12 lg:gap-12">
          {/* Left: Scroll-Synced Real App Feature List */}
          <div className="space-y-3 lg:col-span-6">
            {APP_SCREENS.map((item, idx) => {
              const isSelected = idx === activeIdx;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setActiveIdx(idx)}
                  aria-pressed={isSelected}
                  className={`showcase-step-card group w-full rounded-[24px] border p-5 text-left transition-all duration-200 cursor-pointer ${
                    isSelected
                      ? 'border-[#2D5FD8] bg-[#F3F7FF] shadow-[0_18px_45px_rgba(45,95,216,0.12)]'
                      : 'border-[#E6EEFF] bg-white hover:border-[#CFE0FF] hover:bg-[#FAF8FF]'
                  }`}
                >
                  <div className="flex items-start gap-4">
                    <span
                      className={`mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-xl font-[var(--font-display)] text-xs font-extrabold transition-colors ${
                        isSelected
                          ? 'bg-[#2D5FD8] text-white'
                          : 'bg-[#EEF4FF] text-[#2D5FD8] group-hover:bg-[#DCE6FF]'
                      }`}
                    >
                      {item.step}
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="text-[11px] font-bold uppercase tracking-wider text-[#2D5FD8]">
                        {item.subtitle}
                      </p>
                      <h3 className="mt-0.5 text-base font-extrabold text-[#0B1B3F]">{item.title}</h3>
                      <p className="mt-1.5 text-sm leading-relaxed text-[#5B6784]">
                        {item.description}
                      </p>
                    </div>
                  </div>
                </button>
              );
            })}
          </div>

          {/* Right: Sticky Authentic App Screen Preview Frame */}
          <div className="lg:sticky lg:top-28 lg:col-span-6">
            <div className="rounded-[34px] border border-[#DCE6FF] bg-gradient-to-b from-[#EAF2FF] via-[#F3F7FF] to-white p-5 shadow-[0_24px_65px_rgba(45,95,216,0.12)] sm:p-7">
              <div className="mb-4 flex items-center justify-between gap-3">
                <div>
                  <p className="text-xs font-extrabold text-[#0B1B3F]">{activeScreen.caption}</p>
                  <p className="text-[11px] font-medium text-[#5B6784]">
                    Actual Zenvora Play Store App UI
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setLightboxOpen(true)}
                  aria-label={`Zoom ${activeScreen.title}`}
                  className="inline-flex items-center gap-1.5 rounded-full border border-[#DCE6FF] bg-white px-3 py-1.5 text-xs font-bold text-[#2D5FD8] shadow-xs transition-colors hover:border-[#2D5FD8] cursor-pointer"
                >
                  <Maximize2 className="h-3.5 w-3.5" aria-hidden="true" />
                  <span>Full View</span>
                </button>
              </div>

              <div
                ref={stageImageRef}
                className="mx-auto aspect-[768/1376] w-full max-w-[330px] overflow-hidden rounded-[26px] border border-[#DCE6FF] bg-white shadow-[0_22px_55px_rgba(11,27,63,0.16)]"
              >
                <img
                  src={activeScreen.imageSrc}
                  alt={activeScreen.title}
                  width={768}
                  height={1376}
                  loading="lazy"
                  className="h-full w-full object-cover object-top"
                />
              </div>

              {/* Quick Thumbnail Switcher Bar */}
              <div className="mt-5 grid grid-cols-6 gap-2">
                {APP_SCREENS.map((item, idx) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setActiveIdx(idx)}
                    aria-label={`Show ${item.title}`}
                    className={`overflow-hidden rounded-xl border-2 transition-all cursor-pointer ${
                      idx === activeIdx
                        ? 'border-[#2D5FD8] ring-2 ring-[#2D5FD8]/25 scale-[1.04]'
                        : 'border-transparent opacity-65 hover:opacity-100'
                    }`}
                  >
                    <img
                      src={item.imageSrc}
                      alt=""
                      width={768}
                      height={1376}
                      loading="lazy"
                      className="aspect-[9/16] w-full object-cover object-top"
                    />
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Lightbox Modal for Full Screen Inspection */}
      {lightboxOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label={activeScreen.title}
          onClick={() => setLightboxOpen(false)}
          className="fixed inset-0 z-[70] flex items-center justify-center bg-[#0B1B3F]/75 p-4 backdrop-blur-sm"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="relative max-h-[92vh] w-full max-w-[440px] rounded-[28px] border border-white/20 bg-white p-3 shadow-2xl"
          >
            <button
              type="button"
              onClick={() => setLightboxOpen(false)}
              aria-label="Close full view"
              className="absolute right-5 top-5 z-10 flex h-9 w-9 items-center justify-center rounded-full bg-[#0B1B3F]/80 text-white hover:bg-[#0B1B3F] cursor-pointer"
            >
              <X className="h-4 w-4" aria-hidden="true" />
            </button>
            <img
              src={activeScreen.imageSrc}
              alt={activeScreen.title}
              width={768}
              height={1376}
              className="max-h-[82vh] w-full rounded-[20px] object-contain"
            />
            <p className="mt-2.5 pb-1 text-center text-xs font-extrabold text-[#0B1B3F]">
              {activeScreen.title} · {activeScreen.subtitle}
            </p>
          </div>
        </div>
      )}
    </section>
  );
};
