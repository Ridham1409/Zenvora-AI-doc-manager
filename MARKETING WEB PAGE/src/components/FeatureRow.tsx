import React, { useMemo, useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { useGSAP } from '@gsap/react';
import {
  Check,
  FileImage,
  FileText,
  FolderHeart,
  FolderSearch,
  KeyRound,
  Layers,
  Lock,
  ScanText,
  SlidersHorizontal,
  Star,
  Unlock,
} from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { calculateGovtFormResize } from '../utils/zenvoraLogic';
import { MaskedTextReveal } from './ScrollMotion';
import { Reveal, TiltFrame } from './ZenvoraLogo';

gsap.registerPlugin(ScrollTrigger, useGSAP);

const AutoSortVisual: React.FC = () => {
  const [activeMode, setActiveMode] = useState<'filename' | 'ocr'>('filename');

  return (
    <TiltFrame className="relative mx-auto w-full max-w-[440px]">
      {/* Soft drifting blob behind phone */}
      <div
        aria-hidden="true"
        className="animate-blob-drift pointer-events-none absolute -inset-6 rounded-[40px] bg-gradient-to-br from-[#DCE8FF] via-[#EEF4FF] to-[#E6FAF5] opacity-90 blur-2xl"
      />

      <div className="relative z-10 rounded-[32px] border border-[#DCE6FF] bg-white p-5 shadow-[0_24px_65px_rgba(47,107,255,0.14)]">
        <div className="flex items-center justify-between gap-2 border-b border-[#EEF3FF] pb-3.5">
          <div className="flex items-center gap-2">
            <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-[#EEF4FF] text-[#2F6BFF]">
              <FolderSearch className="h-4 w-4" aria-hidden="true" />
            </span>
            <div>
              <p className="text-xs font-extrabold text-[#0B1B3F]">Smart Auto-Sort Engine</p>
              <p className="text-[11px] text-[#5B6784]">Downloads &amp; Documents</p>
            </div>
          </div>

          <div className="flex rounded-full bg-[#F3F7FF] p-0.5 text-[11px] font-bold">
            <button
              type="button"
              onClick={() => setActiveMode('filename')}
              className={`rounded-full px-2.5 py-1 transition-colors cursor-pointer ${
                activeMode === 'filename'
                  ? 'bg-[#2F6BFF] text-white'
                  : 'text-[#5B6784] hover:text-[#0B1B3F]'
              }`}
            >
              Filename
            </button>
            <button
              type="button"
              onClick={() => setActiveMode('ocr')}
              className={`rounded-full px-2.5 py-1 transition-colors cursor-pointer ${
                activeMode === 'ocr'
                  ? 'bg-[#2F6BFF] text-white'
                  : 'text-[#5B6784] hover:text-[#0B1B3F]'
              }`}
            >
              OCR Fallback
            </button>
          </div>
        </div>

        <div className="mt-4 space-y-2.5">
          {activeMode === 'filename' ? (
            <>
              {[
                { src: 'PAN_Card_2025.pdf', dest: 'Identity', step: 'Filename match' },
                { src: 'Sem6_Marksheet.pdf', dest: 'Education', step: 'Filename match' },
                { src: 'HDFC_Statement_Apr.pdf', dest: 'Finance', step: 'Filename match' },
              ].map((row) => (
                <div
                  key={row.src}
                  className="flex items-center justify-between gap-2 rounded-2xl border border-[#EEF3FF] bg-[#F8FAFF] px-3.5 py-2.5"
                >
                  <div className="min-w-0">
                    <p className="truncate font-mono text-xs font-semibold text-[#0B1B3F]">
                      {row.src}
                    </p>
                    <p className="text-[11px] text-[#5B6784]">{row.step}</p>
                  </div>
                  <span className="shrink-0 rounded-full bg-[#22C7A9]/15 px-2.5 py-1 text-[11px] font-bold text-[#16A34A]">
                    → {row.dest}
                  </span>
                </div>
              ))}
            </>
          ) : (
            <div className="space-y-3">
              <div className="rounded-2xl border border-[#DCE6FF] bg-[#F3F7FF] p-3.5">
                <div className="flex items-center justify-between text-[11px] font-semibold text-[#5B6784]">
                  <span className="font-mono">IMG_2043.jpg</span>
                  <span className="text-[#2F6BFF]">Unrecognised filename</span>
                </div>
                <div className="mt-2.5 flex items-center gap-2 rounded-xl bg-white px-3 py-2 text-xs font-bold text-[#0B1B3F] shadow-sm">
                  <ScanText className="h-4 w-4 shrink-0 text-[#2F6BFF]" aria-hidden="true" />
                  <span>On-device OCR heading: “GUJARAT SECONDARY BOARD”</span>
                </div>
                <div className="mt-2.5 flex items-center justify-between text-xs font-bold text-[#16A34A]">
                  <span>Auto-filed to Education</span>
                  <span>0 KB uploaded ✓</span>
                </div>
              </div>
            </div>
          )}
        </div>
      </div>
    </TiltFrame>
  );
};

const GovtFormVisual: React.FC = () => {
  const [mode, setMode] = useState<'photo' | 'signature'>('photo');
  const [targetKb, setTargetKb] = useState(50);

  const result = useMemo(
    () => calculateGovtFormResize(mode, mode === 'photo' ? 1420 : 320, targetKb),
    [mode, targetKb]
  );

  const handleModeSwitch = (nextMode: 'photo' | 'signature') => {
    setMode(nextMode);
    setTargetKb(nextMode === 'photo' ? 50 : 20);
  };

  return (
    <TiltFrame className="relative mx-auto w-full max-w-[440px]">
      <div
        aria-hidden="true"
        className="animate-blob-drift pointer-events-none absolute -inset-6 rounded-[40px] bg-gradient-to-tr from-[#EAF2FF] via-[#DCE8FF] to-[#F3F7FF] blur-2xl"
      />

      <div
        data-testid="govt-form-resizer"
        className="relative z-10 rounded-[32px] border border-[#DCE6FF] bg-white p-5 shadow-[0_24px_65px_rgba(47,107,255,0.14)]"
      >
        <div className="flex items-center justify-between gap-2 border-b border-[#EEF3FF] pb-3.5">
          <div className="flex items-center gap-2">
            <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-[#EEF4FF] text-[#2F6BFF]">
              <FileImage className="h-4 w-4" aria-hidden="true" />
            </span>
            <div>
              <p className="text-xs font-extrabold text-[#0B1B3F]">Govt Form KB Resizer</p>
              <p className="text-[11px] text-[#5B6784]">Live exact-KB output preview</p>
            </div>
          </div>

          <div className="flex rounded-full bg-[#F3F7FF] p-0.5 text-[11px] font-bold">
            <button
              type="button"
              onClick={() => handleModeSwitch('photo')}
              className={`rounded-full px-3 py-1 transition-colors cursor-pointer ${
                mode === 'photo'
                  ? 'bg-[#2F6BFF] text-white'
                  : 'text-[#5B6784] hover:text-[#0B1B3F]'
              }`}
            >
              Photo
            </button>
            <button
              type="button"
              onClick={() => handleModeSwitch('signature')}
              className={`rounded-full px-3 py-1 transition-colors cursor-pointer ${
                mode === 'signature'
                  ? 'bg-[#2F6BFF] text-white'
                  : 'text-[#5B6784] hover:text-[#0B1B3F]'
              }`}
            >
              Signature
            </button>
          </div>
        </div>

        {/* Live Size Preview Card */}
        <div className="mt-4 grid grid-cols-2 gap-3">
          <div className="rounded-2xl border border-[#EEF3FF] bg-[#F8FAFF] p-3">
            <p className="text-[10px] font-bold uppercase tracking-wider text-[#5B6784]">
              Original
            </p>
            <p className="mt-1 font-[var(--font-display)] text-lg font-extrabold text-[#0B1B3F] tabular-nums">
              {mode === 'photo' ? '1.42 MB' : '320 KB'}
            </p>
            <p className="mt-0.5 text-[11px] text-[#EF4444]">Too large for portal</p>
          </div>

          <div className="rounded-2xl border border-[#BBF7D0] bg-[#F0FDF9] p-3">
            <p className="text-[10px] font-bold uppercase tracking-wider text-[#16A34A]">
              Zenvora Output
            </p>
            <p
              data-testid="govt-resize-output"
              className="mt-1 font-[var(--font-display)] text-lg font-extrabold text-[#16A34A] tabular-nums"
            >
              {result.outputKb} KB
            </p>
            <p className="mt-0.5 text-[11px] font-medium text-[#15803D] tabular-nums">
              {result.widthPx} × {result.heightPx} px ✓
            </p>
          </div>
        </div>

        {/* Interactive Target KB Slider */}
        <div className="mt-4">
          <div className="flex items-center justify-between text-xs font-semibold">
            <label htmlFor="govt-kb-slider" className="text-[#0B1B3F]">
              Target portal limit
            </label>
            <span className="font-mono font-bold text-[#2F6BFF] tabular-nums">
              Max {targetKb} KB
            </span>
          </div>
          <input
            id="govt-kb-slider"
            type="range"
            min={mode === 'signature' ? 10 : 20}
            max={mode === 'signature' ? 50 : 100}
            step={5}
            value={targetKb}
            onChange={(e) => setTargetKb(Number(e.target.value))}
            className="zenvora-range mt-2.5 w-full"
          />
          <div className="mt-2.5 flex flex-wrap gap-2">
            {(mode === 'photo' ? [20, 50, 100] : [10, 20, 30]).map((preset) => (
              <button
                key={preset}
                type="button"
                onClick={() => setTargetKb(preset)}
                className={`rounded-full border px-3 py-1 text-[11px] font-bold transition-colors cursor-pointer ${
                  targetKb === preset
                    ? 'border-[#2F6BFF] bg-[#2F6BFF] text-white'
                    : 'border-[#DCE6FF] bg-white text-[#5B6784] hover:border-[#2F6BFF]'
                }`}
              >
                {preset} KB
              </button>
            ))}
          </div>
        </div>

        <div className="mt-3.5 flex items-center gap-2 rounded-xl border border-emerald-200/90 bg-emerald-50/90 px-3 py-2 text-[11px] font-bold text-emerald-800">
          <Check className="h-3.5 w-3.5 shrink-0 text-emerald-600 stroke-[3]" />
          <span>100% Portal Acceptance: SSC (CGL/CHSL), UPSC, IBPS, NTA (NEET/JEE) &amp; Railways</span>
        </div>

        <p className="mt-3 text-[11px] font-medium text-[#5B6784]">{result.note}</p>
      </div>
    </TiltFrame>
  );
};

const PdfToolkitVisual: React.FC = () => (
  <TiltFrame className="relative mx-auto w-full max-w-[440px]">
    <div
      aria-hidden="true"
      className="animate-blob-drift pointer-events-none absolute -inset-6 rounded-[40px] bg-gradient-to-br from-[#DCE8FF] via-[#EEF4FF] to-[#FFFFFF] blur-2xl"
    />

    <div className="relative z-10 space-y-3">
      {/* Top Staggered Glass Card */}
      <div className="zenvora-card ml-auto w-[92%] p-4">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 items-center justify-center rounded-2xl bg-gradient-to-br from-[#2F6BFF] to-[#5B9BFF] text-white shadow-md">
              <Layers className="h-4 w-4" aria-hidden="true" />
            </span>
            <div>
              <p className="text-xs font-extrabold text-[#0B1B3F]">Merge &amp; Split PDF</p>
              <p className="text-[11px] text-[#5B6784]">Combine 3 scans → 1 clean file</p>
            </div>
          </div>
          <span className="rounded-full bg-[#22C7A9]/15 px-2.5 py-1 text-[11px] font-bold text-[#16A34A]">
            Offline
          </span>
        </div>
      </div>

      {/* Middle Full-Width Card */}
      <div className="zenvora-card border-[#CFE0FF] p-5">
        <div className="flex items-center justify-between">
          <span className="text-xs font-extrabold text-[#0B1B3F]">30+ Built-in PDF Tools</span>
          <span className="text-[11px] font-bold text-[#2F6BFF]">Zero uploads</span>
        </div>
        <div className="mt-3 grid grid-cols-3 gap-2">
          {[
            'JPG ↔ PDF',
            'Compress PDF',
            'Add / Remove',
            'Edit PDF',
            'Rotate Pages',
            'Image Resize',
          ].map((tool) => (
            <div
              key={tool}
              className="rounded-xl border border-[#E6EEFF] bg-[#F3F7FF] px-2.5 py-2 text-center text-[11px] font-bold text-[#0B1B3F]"
            >
              {tool}
            </div>
          ))}
        </div>
      </div>

      {/* Bottom Staggered Card */}
      <div className="zenvora-card w-[90%] p-4">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 items-center justify-center rounded-2xl bg-[#EEF4FF] text-[#2F6BFF]">
              <SlidersHorizontal className="h-4 w-4" aria-hidden="true" />
            </span>
            <div>
              <p className="text-xs font-extrabold text-[#0B1B3F]">Edit &amp; Reorder Pages</p>
              <p className="text-[11px] text-[#5B6784]">Delete blank scans in 1 tap</p>
            </div>
          </div>
          <FileText className="h-4 w-4 text-[#2F6BFF]" aria-hidden="true" />
        </div>
      </div>
    </div>
  </TiltFrame>
);

const FamilyFoldersVisual: React.FC = () => {
  const [locked, setLocked] = useState(true);

  return (
    <TiltFrame className="relative mx-auto w-full max-w-[440px]">
      <div
        aria-hidden="true"
        className="animate-blob-drift pointer-events-none absolute -inset-6 rounded-[40px] bg-gradient-to-tr from-[#DCE8FF] via-[#F3F7FF] to-[#E6FAF5] blur-2xl"
      />

      <div
        data-testid="family-pin-panel"
        className="relative z-10 rounded-[32px] border border-[#DCE6FF] bg-white p-5 shadow-[0_24px_65px_rgba(47,107,255,0.14)]"
      >
        <div className="flex items-center justify-between border-b border-[#EEF3FF] pb-3.5">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#EEF4FF] text-[#2F6BFF]">
              <FolderHeart className="h-4 w-4" aria-hidden="true" />
            </span>
            <div>
              <p className="text-xs font-extrabold text-[#0B1B3F]">Family Folders</p>
              <p className="text-[11px] text-[#5B6784]">Favourites + PIN lock</p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => setLocked((prev) => !prev)}
            className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-[11px] font-bold transition-colors cursor-pointer ${
              locked
                ? 'bg-[#0B1B3F] text-white hover:bg-[#1E3361]'
                : 'bg-[#22C7A9]/15 text-[#16A34A] hover:bg-[#22C7A9]/25'
            }`}
          >
            {locked ? (
              <>
                <Lock className="h-3 w-3" aria-hidden="true" />
                <span>Unlock PIN</span>
              </>
            ) : (
              <>
                <Unlock className="h-3 w-3" aria-hidden="true" />
                <span>PIN Unlocked</span>
              </>
            )}
          </button>
        </div>

        <div className="mt-4 space-y-2.5">
          {[
            { member: 'Ridham', doc: 'Driving Licence · Passport', fav: true },
            { member: 'Parents', doc: 'Senior Citizen ID · Health Card', fav: true },
            { member: 'Personal', doc: 'PAN Card · Tax Docs', fav: false },
          ].map((folder) => (
            <div
              key={folder.member}
              className="flex items-center justify-between rounded-2xl border border-[#EEF3FF] bg-[#F8FAFF] px-3.5 py-3"
            >
              <div className="min-w-0">
                <div className="flex items-center gap-1.5">
                  <p className="text-xs font-extrabold text-[#0B1B3F]">{folder.member}</p>
                  {folder.fav && (
                    <Star
                      className="h-3 w-3 fill-amber-400 text-amber-400"
                      aria-label="Favourite folder"
                    />
                  )}
                </div>
                <p className="mt-0.5 text-[11px] text-[#5B6784]">
                  {locked ? '•••• · PIN protected' : folder.doc}
                </p>
              </div>
              <span className="shrink-0 text-[#2F6BFF]" aria-hidden="true">
                {locked ? <KeyRound className="h-4 w-4" /> : <Check className="h-4 w-4 text-[#16A34A]" />}
              </span>
            </div>
          ))}
        </div>
      </div>
    </TiltFrame>
  );
};

export const FeatureRow: React.FC = () => {
  const sectionRef = useRef<HTMLElement>(null);

  useGSAP(
    () => {
      const root = sectionRef.current;
      if (!root) return;

      const rows = root.querySelectorAll<HTMLElement>('.feature-row-block');
      rows.forEach((row) => {
        const visual = row.querySelector<HTMLElement>('.feature-visual-col');
        const bullets = row.querySelectorAll<HTMLElement>('.feature-bullet-item');

        if (visual) {
          gsap.fromTo(
            visual,
            { y: 34 },
            {
              y: -26,
              ease: 'none',
              scrollTrigger: {
                trigger: row,
                start: 'top bottom',
                end: 'bottom top',
                scrub: 0.7,
              },
            }
          );
        }

        if (bullets.length) {
          gsap.fromTo(
            bullets,
            { autoAlpha: 0, x: -18 },
            {
              autoAlpha: 1,
              x: 0,
              duration: 0.55,
              stagger: 0.1,
              ease: 'power3.out',
              clearProps: 'transform,opacity,visibility',
              scrollTrigger: {
                trigger: row,
                start: 'top 78%',
                once: true,
              },
            }
          );
        }
      });
    },
    { scope: sectionRef }
  );

  const { content } = useRegion();

  const visuals = [
    <AutoSortVisual key="auto-sort" />,
    <GovtFormVisual key="govt-forms" />,
    <PdfToolkitVisual key="pdf-toolkit" />,
    <FamilyFoldersVisual key="family-folders" />,
  ];

  return (
    <section ref={sectionRef} id="features" className="px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
      <div className="mx-auto max-w-[1160px] space-y-20 lg:space-y-28">
        {content.featureRows.map((row, index) => {
          const isReversed = index % 2 === 1;
          return (
            <div
              key={row.id}
              className="feature-row-block grid grid-cols-1 items-center gap-10 lg:grid-cols-12 lg:gap-14"
            >
              {/* Copy Column */}
              <Reveal
                className={`lg:col-span-6 ${isReversed ? 'lg:order-2' : 'lg:order-1'}`}
              >
                <span className="inline-flex items-center gap-2 rounded-full border border-[#DCE6FF] bg-[#F3F7FF] px-3.5 py-1.5 text-xs font-bold text-[#2F6BFF]">
                  <span className="h-1.5 w-1.5 rounded-full bg-[#2F6BFF]" aria-hidden="true" />
                  {row.chip}
                </span>

                <MaskedTextReveal className="mt-4">
                  <h2 className="text-[clamp(26px,3.6vw,40px)] font-extrabold leading-[1.12] tracking-[-0.03em] text-[#0B1B3F]">
                    {row.headingLead}{' '}
                    <span className="zenvora-gradient-text">{row.headingHighlight}</span>
                  </h2>
                </MaskedTextReveal>

                <p className="mt-4 text-base leading-relaxed text-[#5B6784]">{row.description}</p>

                <ul className="mt-6 space-y-3">
                  {row.bullets.map((bullet) => (
                    <li key={bullet} className="feature-bullet-item flex items-start gap-3 text-sm text-[#0B1B3F]">
                      <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-[#2F6BFF]/10 text-[#2F6BFF]">
                        <Check className="h-3 w-3 stroke-[3]" aria-hidden="true" />
                      </span>
                      <span className="font-medium leading-snug text-[#334155]">{bullet}</span>
                    </li>
                  ))}
                </ul>
              </Reveal>

              {/* Interactive Parallax Visual Column */}
              <Reveal
                delay={0.08}
                className={`feature-visual-col lg:col-span-6 ${isReversed ? 'lg:order-1' : 'lg:order-2'}`}
              >
                {visuals[index]}
              </Reveal>
            </div>
          );
        })}
      </div>
    </section>
  );
};
