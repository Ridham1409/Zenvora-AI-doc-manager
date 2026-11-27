import React, { useRef } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { useGSAP } from '@gsap/react';
import { ArrowRight, Cpu, Lock, ShieldCheck, ShieldOff } from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { AppRoute } from '../utils/zenvoraLogic';
import { MaskedTextReveal } from './ScrollMotion';
import { MadeInIndiaBadge, Reveal } from './ZenvoraLogo';

gsap.registerPlugin(ScrollTrigger, useGSAP);

interface PrivacyProps {
  onNavigate: (route: AppRoute) => void;
}

export const Privacy: React.FC<PrivacyProps> = ({ onNavigate }) => {
  const { content, region } = useRegion();
  const sectionRef = useRef<HTMLElement>(null);

  useGSAP(
    () => {
      const root = sectionRef.current;
      if (!root) return;
      const pillars = root.querySelectorAll<HTMLElement>('.privacy-pillar-card');

      gsap.fromTo(
        pillars,
        { autoAlpha: 0, y: 28, scale: 0.96 },
        {
          autoAlpha: 1,
          y: 0,
          scale: 1,
          duration: 0.65,
          stagger: 0.12,
          ease: 'power3.out',
          clearProps: 'transform,opacity,visibility',
          scrollTrigger: {
            trigger: root,
            start: 'top 76%',
            once: true,
          },
        }
      );
    },
    { scope: sectionRef }
  );

  const icons = [
    <Cpu key="cpu" className="h-5 w-5" aria-hidden="true" />,
    <ShieldOff key="no-ai" className="h-5 w-5" aria-hidden="true" />,
    <Lock key="pin" className="h-5 w-5" aria-hidden="true" />,
  ];

  return (
    <section ref={sectionRef} id="privacy" className="px-4 py-12 sm:px-6 lg:px-8 lg:py-20">
      <Reveal className="mx-auto max-w-[1160px]">
        <div className="rounded-[36px] border border-[#DCE6FF] bg-[#F3F7FF] px-6 py-12 shadow-[0_20px_60px_rgba(45,95,216,0.08)] sm:px-10 lg:px-14 lg:py-16">
          <div className="mx-auto max-w-2xl text-center">
            {region === 'india' && (
              <div className="mb-6 flex flex-col items-center gap-2.5">
                <div className="inline-flex items-center gap-2.5 rounded-full border border-orange-300/90 bg-gradient-to-r from-[#FFF5EC] via-white to-[#F0FDF4] px-4 py-1.5 text-xs font-black text-[#C2410C] shadow-sm">
                  <MadeInIndiaBadge className="h-4.5 w-auto" alt="Made in India Lion" />
                  <span>100% SOVEREIGN INDIAN PRIVACY SHIELD · 0 FOREIGN SERVER LEAKS</span>
                </div>
                <div className="inline-flex flex-wrap items-center justify-center gap-2 rounded-2xl border border-emerald-200/80 bg-emerald-50/90 px-4 py-2 text-xs font-bold text-emerald-800 shadow-xs">
                  <span>✈️ <strong>Ultimate Proof:</strong> Turn on Airplane Mode.</span>
                  <span>Zenvora auto-sorts, resizes, and runs Zen AI 100% offline. Zero bytes leave your handset.</span>
                </div>
              </div>
            )}
            <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-[#2D5FD8] to-[#4FC3F0] text-white shadow-[0_14px_30px_rgba(45,95,216,0.35)]">
              <ShieldCheck className="h-7 w-7" aria-hidden="true" />
            </div>
            <MaskedTextReveal className="mt-5">
              <h2 className="text-[clamp(28px,4vw,42px)] font-extrabold leading-[1.1] tracking-[-0.03em] text-[#0B1B3F]">
                {content.privacy.heading}
              </h2>
            </MaskedTextReveal>
            <p className="mt-3 text-base text-[#5B6784]">{content.privacy.subtext}</p>
          </div>

          <div className="mt-10 grid grid-cols-1 gap-5 md:grid-cols-3">
            {content.privacy.pillars.map((pillar, idx) => (
              <div
                key={pillar.title}
                className="privacy-pillar-card rounded-[24px] border border-[#E6EEFF] bg-white p-6 shadow-[0_12px_34px_rgba(45,95,216,0.07)] transition-transform duration-200 hover:-translate-y-1"
              >
                <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#EEF4FF] text-[#2D5FD8]">
                  {icons[idx]}
                </div>
                <h3 className="mt-4 text-base font-extrabold text-[#0B1B3F]">{pillar.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-[#5B6784]">{pillar.description}</p>
              </div>
            ))}
          </div>

          <div className="mt-8 flex justify-center">
            <button
              type="button"
              onClick={() => onNavigate('/privacy-policy')}
              className="group inline-flex items-center gap-2 rounded-full border border-[#DCE6FF] bg-white px-5 py-2.5 text-sm font-bold text-[#2D5FD8] shadow-xs transition-all hover:border-[#2D5FD8] hover:shadow-md cursor-pointer"
            >
              <span>{content.privacy.policyLinkLabel}</span>
              <ArrowRight
                className="h-4 w-4 transition-transform group-hover:translate-x-0.5"
                aria-hidden="true"
              />
            </button>
          </div>
        </div>
      </Reveal>
    </section>
  );
};
