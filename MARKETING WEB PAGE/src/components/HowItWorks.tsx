import React, { useRef } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { useGSAP } from '@gsap/react';
import { FileText, FolderCheck } from 'lucide-react';
import { SITE_CONTENT } from '../data/content';
import { MaskedTextReveal } from './ScrollMotion';
import { Reveal, ZenvoraLogoMark } from './ZenvoraLogo';

gsap.registerPlugin(ScrollTrigger, useGSAP);

export const HowItWorks: React.FC = () => {
  const sectionRef = useRef<HTMLElement>(null);

  const flyingDocs = [
    { name: 'Aadhaar.pdf', dest: 'Identity', yOffset: -34, delay: 0 },
    { name: '10th_Marks.pdf', dest: 'Education', yOffset: 0, delay: 0.7 },
    { name: 'Bank_Stmt.pdf', dest: 'Finance', yOffset: 34, delay: 1.4 },
  ];

  useGSAP(
    () => {
      const root = sectionRef.current;
      if (!root) return;

      const connector = root.querySelector<HTMLElement>('.how-connector-line');
      const cards = root.querySelectorAll<HTMLElement>('.how-step-card');

      if (connector) {
        gsap.fromTo(
          connector,
          { scaleX: 0, transformOrigin: 'left center' },
          {
            scaleX: 1,
            ease: 'none',
            scrollTrigger: {
              trigger: root,
              start: 'top 76%',
              end: 'center 54%',
              scrub: 0.6,
            },
          }
        );
      }

      if (cards.length) {
        gsap.fromTo(
          cards,
          { autoAlpha: 0, y: 30, scale: 0.96 },
          {
            autoAlpha: 1,
            y: 0,
            scale: 1,
            duration: 0.7,
            stagger: 0.14,
            ease: 'power3.out',
            clearProps: 'transform,opacity,visibility',
            scrollTrigger: {
              trigger: root,
              start: 'top 78%',
              once: true,
            },
          }
        );
      }

      const packets = root.querySelectorAll<HTMLElement>('.how-flow-packet');
      if (packets.length) {
        gsap.fromTo(
          packets,
          { x: -105, autoAlpha: 0 },
          {
            x: 105,
            autoAlpha: 1,
            duration: 2.2,
            stagger: 0.65,
            repeat: -1,
            yoyo: false,
            ease: 'power1.inOut',
            scrollTrigger: {
              trigger: root,
              start: 'top 85%',
            },
          }
        );
      }
    },
    { scope: sectionRef }
  );

  return (
    <section ref={sectionRef} id="how-it-works" className="px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
      <div className="mx-auto max-w-[1160px]">
        <div className="mx-auto max-w-2xl text-center">
          <MaskedTextReveal>
            <h2 className="text-[clamp(28px,4vw,44px)] font-extrabold leading-[1.1] tracking-[-0.03em] text-[#0B1B3F]">
              {SITE_CONTENT.howItWorks.headingLead}{' '}
              <span className="zenvora-gradient-text">
                {SITE_CONTENT.howItWorks.headingHighlight}
              </span>
            </h2>
          </MaskedTextReveal>
        </div>

        {/* Horizontal Connected 3 Steps */}
        <div className="relative mt-12 grid grid-cols-1 gap-6 md:grid-cols-3">
          <div
            aria-hidden="true"
            className="how-connector-line pointer-events-none absolute left-[16%] right-[16%] top-9 hidden h-[2px] bg-gradient-to-r from-[#DCE6FF] via-[#2D5FD8] to-[#22C7A9] md:block"
          />

          {SITE_CONTENT.howItWorks.steps.map((step) => (
            <div key={step.num} className="how-step-card zenvora-card relative h-full p-6 text-center">
              <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-gradient-to-br from-[#2D5FD8] to-[#4FC3F0] font-[var(--font-display)] text-sm font-extrabold text-white shadow-[0_10px_24px_rgba(45,95,216,0.38)]">
                {step.num}
              </div>
              <h3 className="mt-5 text-lg font-extrabold text-[#0B1B3F]">{step.title}</h3>
              <p className="mt-2 text-sm leading-relaxed text-[#5B6784]">{step.description}</p>
            </div>
          ))}
        </div>

        {/* On-Device Sorting Flow Visual using REAL Zenvora Mark */}
        <Reveal delay={0.12} className="mt-10">
          <div className="relative overflow-hidden rounded-[32px] border border-[#DCE6FF] bg-gradient-to-r from-[#F3F7FF] via-white to-[#EEF4FF] p-6 shadow-[0_20px_55px_rgba(45,95,216,0.08)] sm:p-8">
            <div className="grid grid-cols-1 items-center gap-6 md:grid-cols-[1fr_1.4fr_1fr]">
              <div className="space-y-2">
                <p className="text-[11px] font-bold uppercase tracking-wider text-[#5B6784]">
                  Scattered Downloads
                </p>
                {flyingDocs.map((doc) => (
                  <div
                    key={doc.name}
                    className="flex items-center gap-2 rounded-xl border border-[#E2E8F0] bg-white px-3 py-2 text-xs font-semibold text-[#334155] shadow-xs"
                  >
                    <FileText className="h-3.5 w-3.5 text-[#5B6784]" aria-hidden="true" />
                    <span className="font-mono">{doc.name}</span>
                  </div>
                ))}
              </div>

              <div className="relative flex min-h-[130px] flex-col items-center justify-center">
                <div
                  aria-hidden="true"
                  className="pointer-events-none absolute inset-x-2 top-1/2 h-[2px] -translate-y-1/2 bg-gradient-to-r from-[#DCE6FF] via-[#2D5FD8] to-[#22C7A9]"
                />
                {flyingDocs.map((doc) => (
                  <span
                    key={`packet-${doc.name}`}
                    aria-hidden="true"
                    className="how-flow-packet pointer-events-none absolute top-1/2 hidden h-2.5 w-2.5 -translate-y-1/2 rounded-full bg-[#2D5FD8] shadow-[0_0_10px_#4FC3F0] md:block"
                  />
                ))}
                <div className="relative z-10 inline-flex items-center gap-2.5 rounded-full border border-[#CFE0FF] bg-white px-4 py-2 text-xs font-bold text-[#0B1B3F] shadow-[0_12px_28px_rgba(45,95,216,0.18)]">
                  <ZenvoraLogoMark className="h-5 w-5" />
                  <span>On-Device AI Engine</span>
                </div>
              </div>

              <div className="space-y-2">
                <p className="text-[11px] font-bold uppercase tracking-wider text-[#2D5FD8]">
                  Local Zenvora Folders
                </p>
                {flyingDocs.map((doc) => (
                  <div
                    key={doc.dest}
                    className="flex items-center justify-between rounded-xl border border-[#DCE6FF] bg-white px-3 py-2 text-xs font-bold text-[#0B1B3F] shadow-xs"
                  >
                    <span className="inline-flex items-center gap-2">
                      <FolderCheck className="h-3.5 w-3.5 text-[#2D5FD8]" aria-hidden="true" />
                      <span>{doc.dest}</span>
                    </span>
                    <span className="text-[10px] font-bold text-[#16A34A]">Sorted</span>
                  </div>
                ))}
              </div>
            </div>

            <p className="mt-6 text-center text-xs font-semibold text-[#5B6784]">
              {SITE_CONTENT.howItWorks.caption}
            </p>
          </div>
        </Reveal>
      </div>
    </section>
  );
};
