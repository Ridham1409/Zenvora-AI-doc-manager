import React, { useRef } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { useGSAP } from '@gsap/react';
import { AlertCircle, CheckCircle2, FileWarning, FolderCheck } from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { MaskedTextReveal } from './ScrollMotion';
import { Reveal } from './ZenvoraLogo';

gsap.registerPlugin(ScrollTrigger, useGSAP);

export const BeforeAfter: React.FC = () => {
  const { content } = useRegion();
  const sectionRef = useRef<HTMLElement>(null);
  const { before, after } = content.beforeAfter;

  useGSAP(
    () => {
      const root = sectionRef.current;
      if (!root) return;

      const curvePath = root.querySelector<SVGPathElement>('.before-after-curve');
      const arrowHead = root.querySelector<SVGPathElement>('.before-after-head');
      if (!curvePath || !arrowHead) return;

      const curveLen = curvePath.getTotalLength();
      const headLen = arrowHead.getTotalLength();

      gsap.set(curvePath, { strokeDasharray: curveLen, strokeDashoffset: curveLen });
      gsap.set(arrowHead, { strokeDasharray: headLen, strokeDashoffset: headLen });

      const tl = gsap.timeline({
        scrollTrigger: {
          trigger: root,
          start: 'top 72%',
          end: 'center 52%',
          scrub: 0.7,
        },
      });

      tl.to(curvePath, { strokeDashoffset: 0, duration: 1, ease: 'none' }).to(
        arrowHead,
        { strokeDashoffset: 0, duration: 0.35, ease: 'none' },
        '-=0.15'
      );
    },
    { scope: sectionRef }
  );

  return (
    <section ref={sectionRef} className="px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
      <div className="mx-auto max-w-[1160px]">
        <div className="mx-auto max-w-2xl text-center">
          <MaskedTextReveal>
            <h2 className="text-[clamp(28px,4vw,44px)] font-extrabold leading-[1.1] tracking-[-0.03em] text-[#0B1B3F]">
              {content.beforeAfter.headingLead}{' '}
              <span className="zenvora-gradient-text">
                {content.beforeAfter.headingHighlight}
              </span>
            </h2>
          </MaskedTextReveal>
          <Reveal delay={0.08}>
            <p className="mt-4 text-base text-[#5B6784]">{content.beforeAfter.subtext}</p>
          </Reveal>
        </div>

        <div className="relative mt-12 rounded-[36px] border border-[#E1ECFF] bg-gradient-to-b from-[#EAF2FF]/80 via-[#F3F7FF] to-[#FFFFFF] px-5 py-12 shadow-[0_24px_65px_rgba(45,95,216,0.08)] sm:px-10 lg:px-14 lg:py-16">
          <div className="grid grid-cols-1 items-center gap-10 lg:grid-cols-[1fr_auto_1fr] lg:gap-6">
            <Reveal>
              <div className="group relative mx-auto w-full max-w-[440px]">
                <div className="absolute -top-5 right-4 z-20 inline-flex items-center gap-1.5 rounded-full border border-[#FECACA] bg-white px-4 py-2 text-xs font-bold text-[#EF4444] shadow-[0_14px_30px_rgba(239,68,68,0.18)]">
                  <AlertCircle className="h-4 w-4 shrink-0" aria-hidden="true" />
                  <span>{before.badge}</span>
                </div>

                <div className="zenvora-card p-6 transition-transform duration-300 ease-out lg:-rotate-2 lg:group-hover:rotate-0">
                  <div className="flex items-center justify-between border-b border-[#EEF3FF] pb-4">
                    <div>
                      <span className="inline-block rounded-full bg-[#FEF2F2] px-2.5 py-0.5 text-[10px] font-bold tracking-wider text-[#EF4444]">
                        {before.label}
                      </span>
                      <h3 className="mt-1.5 text-lg font-extrabold text-[#0B1B3F]">
                        {before.title}
                      </h3>
                    </div>
                    <FileWarning className="h-6 w-6 text-[#EF4444]/80" aria-hidden="true" />
                  </div>

                  <ul className="mt-4 space-y-2.5">
                    {before.files.map((file) => (
                      <li
                        key={file.name}
                        className="flex items-center justify-between gap-3 rounded-2xl border border-[#F1F5F9] bg-[#F8FAFC] px-3.5 py-2.5"
                      >
                        <div className="min-w-0">
                          <p className="truncate font-mono text-xs font-semibold text-[#334155]">
                            {file.name}
                          </p>
                          <p className="text-[11px] text-[#64708A]">{file.meta}</p>
                        </div>
                        <span className="shrink-0 rounded-md bg-[#FEE2E2] px-2 py-0.5 text-[10px] font-semibold text-[#DC2626]">
                          Unsorted
                        </span>
                      </li>
                    ))}
                  </ul>
                </div>
              </div>
            </Reveal>

            <div className="flex items-center justify-center py-2 lg:py-0" aria-hidden="true">
              <svg
                viewBox="0 0 110 72"
                fill="none"
                className="h-14 w-24 rotate-90 text-[#2D5FD8] lg:h-16 lg:w-28 lg:rotate-0"
              >
                <defs>
                  <linearGradient id="beforeAfterArrowGrad" x1="8" y1="52" x2="98" y2="42">
                    <stop offset="0%" stopColor="#4FC3F0" />
                    <stop offset="100%" stopColor="#2D5FD8" />
                  </linearGradient>
                </defs>
                <path
                  className="before-after-curve"
                  d="M 8 52 C 34 14, 72 14, 98 42"
                  stroke="url(#beforeAfterArrowGrad)"
                  strokeWidth="3.5"
                  strokeLinecap="round"
                />
                <path
                  className="before-after-head"
                  d="M 86 43 L 99 43 L 96 30"
                  stroke="#2D5FD8"
                  strokeWidth="3.5"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              </svg>
            </div>

            <Reveal delay={0.1}>
              <div className="group relative mx-auto w-full max-w-[440px]">
                <div className="absolute -top-5 left-4 z-20 inline-flex items-center gap-1.5 rounded-full border border-[#BBF7D0] bg-white px-4 py-2 text-xs font-bold text-[#16A34A] shadow-[0_14px_30px_rgba(22,163,74,0.18)]">
                  <CheckCircle2 className="h-4 w-4 shrink-0" aria-hidden="true" />
                  <span>{after.badge}</span>
                </div>

                <div className="zenvora-card border-[#CFE0FF] p-6 shadow-[0_24px_65px_rgba(45,95,216,0.16)] transition-transform duration-300 ease-out lg:rotate-2 lg:group-hover:rotate-0">
                  <div className="flex items-center justify-between border-b border-[#EEF3FF] pb-4">
                    <div>
                      <span className="inline-block rounded-full bg-[#DCFCE7] px-2.5 py-0.5 text-[10px] font-bold tracking-wider text-[#16A34A]">
                        {after.label}
                      </span>
                      <h3 className="mt-1.5 text-lg font-extrabold text-[#0B1B3F]">
                        {after.title}
                      </h3>
                    </div>
                    <FolderCheck className="h-6 w-6 text-[#2D5FD8]" aria-hidden="true" />
                  </div>

                  <div className="mt-4 grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                    {after.folders.map((folder) => (
                      <div
                        key={folder.name}
                        className="rounded-2xl border border-[#E6EEFF] bg-[#F3F7FF]/75 p-3.5 transition-colors hover:border-[#2D5FD8]/40"
                      >
                        <div className="flex items-center gap-2">
                          <span
                            className="h-2.5 w-2.5 rounded-full"
                            style={{ backgroundColor: folder.color }}
                            aria-hidden="true"
                          />
                          <p className="text-sm font-bold text-[#0B1B3F]">{folder.name}</p>
                        </div>
                        <p className="mt-1 text-xs leading-snug text-[#5B6784]">{folder.count}</p>
                      </div>
                    ))}
                  </div>

                  <div className="mt-4 flex items-center justify-between rounded-2xl bg-[#F0FDF9] px-3.5 py-2.5 text-xs font-semibold text-[#16A34A]">
                    <span>Filename + on-device OCR heading sort</span>
                    <span>0 KB uploaded</span>
                  </div>
                </div>
              </div>
            </Reveal>
          </div>
        </div>
      </div>
    </section>
  );
};
