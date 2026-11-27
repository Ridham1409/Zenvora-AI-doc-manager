import React, { useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { useGSAP } from '@gsap/react';
import {
  ArrowRight,
  Bell,
  Check,
  FileText,
  FolderOpen,
  GraduationCap,
  Home,
  IdCard,
  Landmark,
  Lock,
  Menu,
  Plus,
  QrCode,
  ScanLine,
  Search,
  Settings,
  ShieldCheck,
  Sparkles,
  WifiOff,
} from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { COMPANY_WEBSITE } from '../data/content';
import {
  MadeInIndiaBadge,
  StoreBadgePair,
  ZenAiMark,
  ZenvoraLogoMark,
  ZenvoraWordmark,
} from './ZenvoraLogo';
import { withBaseUrl } from '../utils/zenvoraLogic';

gsap.registerPlugin(ScrollTrigger, useGSAP);

interface HeroProps {
  onOpenPlayModal: () => void;
  onScrollTo?: (hash: string) => void;
}

type PhoneTab = 'home' | 'folders' | 'zenai' | 'scanner';

export const Hero: React.FC<HeroProps> = ({ onOpenPlayModal, onScrollTo }) => {
  const { content, region } = useRegion();
  const sectionRef = useRef<HTMLElement>(null);
  const phoneRef = useRef<HTMLDivElement>(null);
  const copyRef = useRef<HTMLDivElement>(null);
  const logoBadgeRef = useRef<HTMLSpanElement>(null);
  const [phoneTab, setPhoneTab] = useState<PhoneTab>('home');

  useGSAP(
    () => {
      const section = sectionRef.current;
      const phone = phoneRef.current;
      const copy = copyRef.current;
      const logoBadge = logoBadgeRef.current;
      if (!section || !phone || !copy) return;

      const leftOrbits = section.querySelectorAll<HTMLElement>('.hero-orbit-left');
      const rightOrbits = section.querySelectorAll<HTMLElement>('.hero-orbit-right');
      const flowPaths = section.querySelectorAll<SVGPathElement>('.hero-flow-path');

      // Draw SVG connector beams linking floating feature cards to the phone UI
      flowPaths.forEach((p) => {
        const len = p.getTotalLength();
        gsap.set(p, { strokeDasharray: len, strokeDashoffset: len });
      });

      // Cinematic initial Hero choreography
      const intro = gsap.timeline({ defaults: { ease: 'power3.out' } });
      intro
        .fromTo(
          '.hero-stagger',
          { autoAlpha: 0, y: 30, scale: 0.98 },
          {
            autoAlpha: 1,
            y: 0,
            scale: 1,
            duration: 0.78,
            stagger: 0.08,
            clearProps: 'transform,opacity,visibility',
          }
        )
        .fromTo(
          logoBadge,
          { scale: 0.6, rotation: -18, autoAlpha: 0 },
          { scale: 1, rotation: -3, autoAlpha: 1, duration: 0.7, ease: 'back.out(1.7)' },
          0.18
        )
        .fromTo(
          phone,
          { autoAlpha: 0, y: 54, scale: 0.92 },
          {
            autoAlpha: 1,
            y: 0,
            scale: 1,
            duration: 0.9,
            ease: 'power4.out',
            clearProps: 'opacity,visibility',
          },
          '-=0.45'
        )
        .fromTo(
          '.hero-orbit-badge',
          { autoAlpha: 0, y: 20, scale: 0.86 },
          {
            autoAlpha: 1,
            y: 0,
            scale: 1,
            duration: 0.6,
            stagger: 0.09,
            ease: 'back.out(1.4)',
            clearProps: 'opacity,visibility',
          },
          '-=0.45'
        )
        .to(
          flowPaths,
          {
            strokeDashoffset: 0,
            duration: 1.1,
            stagger: 0.14,
            ease: 'power2.out',
          },
          '-=0.4'
        );

      // Continuous ambient floating micro-motion for orbit badges & phone
      leftOrbits.forEach((el, i) => {
        gsap.to(el, {
          y: '-=10',
          duration: 2.5 + i * 0.4,
          repeat: -1,
          yoyo: true,
          ease: 'sine.inOut',
          delay: 0.9 + i * 0.2,
        });
      });
      rightOrbits.forEach((el, i) => {
        gsap.to(el, {
          y: '+=10',
          duration: 2.8 + i * 0.4,
          repeat: -1,
          yoyo: true,
          ease: 'sine.inOut',
          delay: 1.0 + i * 0.2,
        });
      });
      gsap.to(phone, {
        y: '-=8',
        duration: 3.4,
        repeat: -1,
        yoyo: true,
        ease: 'sine.inOut',
        delay: 1.2,
      });

      // Scroll-driven depth parallax across the entire Hero stage
      const scrollTl = gsap.timeline({
        scrollTrigger: {
          trigger: section,
          start: 'top top',
          end: 'bottom top',
          scrub: 0.75,
        },
      });

      scrollTl
        .to(copy, { y: -42, autoAlpha: 0.35, ease: 'none' }, 0)
        .to(phone, { y: -64, scale: 1.03, ease: 'none' }, 0)
        .to(leftOrbits, { x: -34, y: -48, ease: 'none' }, 0)
        .to(rightOrbits, { x: 34, y: -56, ease: 'none' }, 0);
    },
    { scope: sectionRef }
  );

  const handleExploreApp = (e: React.MouseEvent<HTMLAnchorElement>) => {
    e.preventDefault();
    if (onScrollTo) {
      onScrollTo('#app-showcase');
    } else {
      document.querySelector('#app-showcase')?.scrollIntoView({ behavior: 'smooth' });
    }
  };

  return (
    <section
      ref={sectionRef}
      id="top"
      className="zenvora-hero-surface relative w-full overflow-hidden pb-12 pt-28 sm:pt-32 lg:pb-20"
    >
      {/* India Edition: Dedicated hero watercolor Tiranga texture layer */}
      {region === 'india' && (
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 z-0 overflow-hidden select-none"
        >
          <img
            src={withBaseUrl('assets/hero-tiranga-bg.jpg')}
            alt=""
            aria-hidden="true"
            className="h-full w-full object-cover object-top opacity-35 mix-blend-multiply sm:opacity-40"
          />
          <div className="absolute inset-0 bg-gradient-to-b from-white/20 via-transparent to-white/95" />
        </div>
      )}

      {/* Full-bleed atmospheric dot-matrix + soft animated ambient sky glows */}
      <div
        aria-hidden="true"
        className="zenvora-dot-grid pointer-events-none absolute inset-0 opacity-60"
      />
      <div
        aria-hidden="true"
        className={`animate-blob-drift pointer-events-none absolute -left-32 top-16 h-96 w-96 rounded-full blur-3xl transition-colors duration-500 ${
          region === 'india' ? 'bg-[#FF671F]/16' : 'bg-[#4FC3F0]/22'
        }`}
      />
      <div
        aria-hidden="true"
        className={`animate-blob-drift pointer-events-none absolute -right-28 top-28 h-[420px] w-[420px] rounded-full blur-3xl transition-colors duration-500 ${
          region === 'india' ? 'bg-[#138808]/14' : 'bg-[#2D5FD8]/18'
        }`}
      />

      <div className="relative z-10 mx-auto max-w-[1240px] px-4 sm:px-6 lg:px-8">
        <div ref={copyRef} className="mx-auto flex max-w-4xl flex-col items-center text-center">
          {region === 'india' ? (
            <div className="hero-stagger inline-flex flex-wrap items-center justify-center gap-2.5 sm:gap-3">
              <div className="inline-flex items-center gap-2.5 rounded-full border border-orange-300/90 bg-gradient-to-r from-[#FFF5EC] via-[#FFFFFF] to-[#F0FDF4] px-4 py-2 shadow-[0_8px_24px_rgba(255,103,31,0.16),0_2px_8px_rgba(22,163,74,0.1)] backdrop-blur-md">
                <MadeInIndiaBadge className="h-5 w-auto" alt="Made in India Lion" />
                <span className="h-3.5 w-[1px] bg-orange-200" aria-hidden="true" />
                <span className="text-[12px] font-black tracking-wider text-[#C2410C] uppercase">
                  Made in India
                </span>
                <span className="h-3.5 w-[1px] bg-orange-200" aria-hidden="true" />
                <span className="text-[10.5px] font-extrabold tracking-wide text-[#0B1B3F] uppercase">
                  100% On-Device AI · Zero Cloud Uploads
                </span>
              </div>
              <a
                href={COMPANY_WEBSITE}
                target="_blank"
                rel="noreferrer"
                className="group inline-flex items-center gap-2 rounded-full border border-[#CBD5E1] bg-white/95 px-3.5 py-2 text-[11.5px] font-bold text-[#0B1B3F] shadow-[0_4px_16px_rgba(15,23,42,0.08)] backdrop-blur-md transition-all duration-200 hover:-translate-y-0.5 hover:border-[#2D5FD8] hover:bg-[#F3F7FF] hover:text-[#2D5FD8] hover:shadow-[0_8px_20px_rgba(45,95,216,0.18)] cursor-pointer"
                title="Visit Xpeartz Technologies"
              >
                <span className="relative flex h-2 w-2">
                  <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-[#2D5FD8] opacity-75" />
                  <span className="relative inline-flex h-2 w-2 rounded-full bg-[#2D5FD8]" />
                </span>
                <span className="tracking-wide">
                  Made by <strong className="font-black text-[#2D5FD8]">Xpeartz Technologies</strong>
                </span>
                <ArrowRight className="h-3 w-3 text-[#2D5FD8] transition-transform duration-200 group-hover:translate-x-0.5" aria-hidden="true" />
              </a>
            </div>
          ) : (
            <div className="hero-stagger inline-flex flex-wrap items-center justify-center gap-2.5 sm:gap-3">
              <div className="inline-flex items-center gap-2 rounded-full border border-[#DCE6FF] bg-white/95 px-4 py-2 shadow-[0_4px_16px_rgba(45,95,216,0.08)] backdrop-blur-md">
                <span className="relative flex h-2 w-2">
                  <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-emerald-400 opacity-75" />
                  <span className="relative inline-flex h-2 w-2 rounded-full bg-emerald-500" />
                </span>
                <span className="text-[11px] font-extrabold tracking-wider text-[#2D5FD8] uppercase">
                  {content.hero.badge}
                </span>
              </div>
              <a
                href={COMPANY_WEBSITE}
                target="_blank"
                rel="noreferrer"
                className="group inline-flex items-center gap-2 rounded-full border border-[#CBD5E1] bg-white/95 px-3.5 py-2 text-[11.5px] font-bold text-[#0B1B3F] shadow-[0_4px_16px_rgba(15,23,42,0.08)] backdrop-blur-md transition-all duration-200 hover:-translate-y-0.5 hover:border-[#2D5FD8] hover:bg-[#F3F7FF] hover:text-[#2D5FD8] hover:shadow-[0_8px_20px_rgba(45,95,216,0.18)] cursor-pointer"
                title="Visit Xpeartz Technologies"
              >
                <span className="relative flex h-2 w-2">
                  <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-[#2D5FD8] opacity-75" />
                  <span className="relative inline-flex h-2 w-2 rounded-full bg-[#2D5FD8]" />
                </span>
                <span className="tracking-wide">
                  Made by <strong className="font-black text-[#2D5FD8]">Xpeartz Technologies</strong>
                </span>
                <ArrowRight className="h-3 w-3 text-[#2D5FD8] transition-transform duration-200 group-hover:translate-x-0.5" aria-hidden="true" />
              </a>
            </div>
          )}

          <h1 className="hero-stagger mt-4 text-[clamp(36px,6vw,72px)] font-extrabold leading-[1.06] tracking-[-0.03em] text-[#0B1B3F]">
            <span className="block">
              {content.hero.headlineLine1}{' '}
              <span className="zenvora-gradient-text">{content.hero.headlineHighlight}</span>
            </span>
            <span className="mt-1.5 block">
              <span
                ref={logoBadgeRef}
                className="mr-3 inline-flex h-[0.88em] w-[0.88em] -rotate-3 items-center justify-center rounded-2xl bg-white p-1.5 shadow-[0_14px_32px_rgba(45,95,216,0.24)] ring-1 ring-[#DCE6FF] align-[-0.14em]"
              >
                <ZenvoraLogoMark priority className="h-full w-full" />
              </span>
              <span>{content.hero.headlineLine2}</span>
            </span>
          </h1>

          <p className="hero-stagger mt-6 max-w-2xl text-base leading-relaxed text-[#43506E] sm:text-lg">
            {content.hero.subtext}
          </p>

          <div className="hero-stagger mt-8 flex flex-col items-center gap-3.5">
            <StoreBadgePair onAppleClick={onOpenPlayModal} />

            <div className="flex flex-wrap items-center justify-center gap-3">
              <button
                type="button"
                onClick={onOpenPlayModal}
                className="inline-flex min-h-[42px] items-center gap-2 rounded-full border border-[#DCE6FF] bg-white/90 px-4 py-2 text-xs font-bold text-[#0B1B3F] shadow-xs transition-all hover:border-[#2D5FD8] hover:text-[#2D5FD8] cursor-pointer"
              >
                <QrCode className="h-3.5 w-3.5 text-[#2D5FD8]" aria-hidden="true" />
                <span>Scan Play Store QR Code</span>
              </button>

              <a
                href="#app-showcase"
                onClick={handleExploreApp}
                className="inline-flex min-h-[42px] items-center gap-1.5 rounded-full border border-[#DCE6FF] bg-white/75 px-4 py-2 text-xs font-bold text-[#0B1B3F] transition-all hover:border-[#2D5FD8] hover:bg-white"
              >
                <span>{content.hero.secondaryCta}</span>
                <ArrowRight className="h-3.5 w-3.5 text-[#2D5FD8]" aria-hidden="true" />
              </a>
            </div>
          </div>

          <ul className="hero-stagger mt-5 flex flex-wrap items-center justify-center gap-x-6 gap-y-2 text-xs font-semibold text-[#43506E]">
            {region === 'india' ? (
              <>
                <li className="inline-flex items-center gap-1.5 font-black text-[#C2410C]">
                  <MadeInIndiaBadge className="h-4 w-auto" alt="Made in India" />
                  <span>100% Made in Bharat</span>
                </li>
                <li className="inline-flex items-center gap-1.5 font-bold text-emerald-700">
                  <span className="flex h-4 w-4 items-center justify-center rounded-full bg-emerald-100 text-[10px]">
                    ✈️
                  </span>
                  <span>Works in Airplane Mode (0 KB Uploaded)</span>
                </li>
                <li className="inline-flex items-center gap-1.5 font-bold text-[#0B1B3F]">
                  <ShieldCheck className="h-4 w-4 text-[#2D5FD8]" aria-hidden="true" />
                  <span>Aadhaar &amp; PAN Safe Vault</span>
                </li>
                <li className="inline-flex items-center gap-1.5 font-bold text-[#0B1B3F]">
                  <Check className="h-3.5 w-3.5 text-emerald-600 stroke-[3]" aria-hidden="true" />
                  <span>100% Govt Exam Portal Compliant</span>
                </li>
              </>
            ) : (
              content.hero.trustItems.map((item) => (
                <li key={item} className="inline-flex items-center gap-1.5">
                  <span className="flex h-4 w-4 items-center justify-center rounded-full bg-[#10B981]/15 text-[#10B981]">
                    <Check className="h-2.5 w-2.5 stroke-[3]" aria-hidden="true" />
                  </span>
                  <span>{item}</span>
                </li>
              ))
            )}
          </ul>
        </div>

        <div className="relative z-10 mx-auto mt-12 flex max-w-[980px] flex-col items-center justify-center lg:mt-14">
          <svg
            viewBox="0 0 900 460"
            fill="none"
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 hidden h-full w-full lg:block"
          >
            <path
              className="hero-flow-path"
              d="M 190 78 C 280 78, 300 155, 345 180"
              stroke="#2D5FD8"
              strokeOpacity="0.28"
              strokeWidth="2"
              strokeDasharray="5 5"
            />
            <path
              className="hero-flow-path"
              d="M 710 88 C 620 88, 600 165, 555 185"
              stroke="#4FC3F0"
              strokeOpacity="0.45"
              strokeWidth="2"
            />
            <path
              className="hero-flow-path"
              d="M 210 340 C 295 340, 310 295, 345 280"
              stroke="#7C3AED"
              strokeOpacity="0.28"
              strokeWidth="2"
            />
            <path
              className="hero-flow-path"
              d="M 695 345 C 610 345, 595 295, 555 285"
              stroke="#10B981"
              strokeOpacity="0.35"
              strokeWidth="2"
            />
          </svg>

          {/* Desktop Floating Glass Badges with Differential Scroll Parallax */}
          <div
            aria-hidden="true"
            className="hero-orbit-badge hero-orbit-left animate-float-a zenvora-glass-card absolute left-2 top-8 z-20 hidden items-center gap-2.5 px-4 py-3 lg:flex xl:left-6"
          >
            <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-[#10B981]/15 text-[#10B981]">
              <IdCard className="h-4 w-4" />
            </span>
            <span className="text-xs font-bold text-[#0B1B3F]">
              {content.hero.orbitCards.topLeft}
            </span>
          </div>

          <div
            aria-hidden="true"
            className="hero-orbit-badge hero-orbit-right animate-float-b zenvora-glass-card absolute right-2 top-10 z-20 hidden items-center gap-2.5 px-4 py-3 lg:flex xl:right-6"
          >
            <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-[#2D5FD8]/12 text-[#2D5FD8]">
              <ScanLine className="h-4 w-4" />
            </span>
            <span className="text-xs font-bold text-[#0B1B3F]">
              {content.hero.orbitCards.topRight}
            </span>
          </div>

          <div
            aria-hidden="true"
            className="hero-orbit-badge hero-orbit-left animate-float-c zenvora-glass-card absolute bottom-20 left-6 z-20 hidden items-center gap-2.5 px-4 py-3 lg:flex xl:left-14"
          >
            <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-[#8B5CF6]/12 text-[#7C3AED]">
              <Lock className="h-4 w-4" />
            </span>
            <span className="text-xs font-bold text-[#0B1B3F]">PIN + Biometric Vault</span>
          </div>

          <div
            aria-hidden="true"
            className="hero-orbit-badge hero-orbit-right animate-float-d zenvora-glass-card absolute bottom-16 right-4 z-20 hidden max-w-[235px] items-center gap-2.5 px-4 py-3 lg:flex xl:right-10"
          >
            <ZenAiMark className="h-7 w-7 shrink-0" />
            <div>
              <p className="text-[11px] font-bold uppercase tracking-wide text-[#2D5FD8]">
                {content.hero.orbitCards.bottomRightTitle}
              </p>
              <p className="text-xs font-bold text-[#0B1B3F]">
                {content.hero.orbitCards.bottomRightBody}
              </p>
            </div>
          </div>

          <div
            ref={phoneRef}
            data-testid="hero-phone-mockup"
            className="relative z-10 w-full max-w-[322px] rounded-[42px] border-[7px] border-[#0B1B3F] bg-[#0B1B3F] p-1.5 shadow-[0_32px_80px_rgba(11,27,63,0.28)]"
          >
            <div className="relative overflow-hidden rounded-[34px] bg-[#F6F8FC] text-[#1B2540]">
              <div
                aria-hidden="true"
                className="animate-scan-beam pointer-events-none absolute inset-x-0 top-0 z-20 h-16 bg-gradient-to-b from-[#4FC3F0]/14 via-[#2D5FD8]/6 to-transparent"
              />

              <div className="flex justify-center pt-2">
                <span className="h-2.5 w-2.5 rounded-full bg-[#0B1B3F]" aria-hidden="true" />
              </div>

              <div className="flex items-center justify-between px-3.5 pb-2 pt-1.5">
                <div className="flex items-center gap-2">
                  <span className="flex h-8 w-8 items-center justify-center rounded-full border border-white bg-white/80 shadow-xs">
                    <Menu className="h-4 w-4 text-[#1B2540]" aria-hidden="true" />
                  </span>
                  <ZenvoraWordmark compact />
                </div>

                <div className="flex items-center gap-1.5">
                  <span className="relative flex h-8 w-8 items-center justify-center rounded-full border border-white bg-white/80 shadow-xs">
                    <Bell className="h-3.5 w-3.5 text-[#1B2540]" aria-hidden="true" />
                    <span className="absolute -right-0.5 -top-0.5 flex h-4 w-4 items-center justify-center rounded-full bg-[#EF4444] text-[9px] font-extrabold text-white">
                      2
                    </span>
                  </span>
                  <span className="flex h-8 w-8 items-center justify-center rounded-full border border-white bg-white/80 shadow-xs">
                    <Search className="h-3.5 w-3.5 text-[#1B2540]" aria-hidden="true" />
                  </span>
                </div>
              </div>

              {phoneTab === 'home' && (
                <div className="px-3.5 pb-3 pt-1">
                  <div className="flex items-center justify-between">
                    <div>
                      <p className="font-[var(--font-display)] text-sm font-extrabold text-[#1B2540]">
                        Good afternoon
                      </p>
                      <span className="mt-0.5 inline-flex items-center gap-1 rounded-full bg-[#ECFDF5] px-2 py-0.5 text-[9.5px] font-bold text-[#0D9488]">
                        <WifiOff className="h-2.5 w-2.5" aria-hidden="true" />
                        <span>Works offline · Stays on phone</span>
                      </span>
                    </div>
                  </div>

                  <div className="mt-2.5 flex items-center gap-2 rounded-2xl border border-[#E2E8F0] bg-white px-3 py-2 text-[11px] text-[#64708A] shadow-xs">
                    <Search className="h-3.5 w-3.5 text-[#64708A]" aria-hidden="true" />
                    <span>Search documents, text, names…</span>
                  </div>

                  <div className="mt-3">
                    <div className="flex items-center justify-between">
                      <p className="text-xs font-extrabold text-[#1B2540]">Categories</p>
                      <span className="text-[10px] font-bold text-[#2D5FD8]">View All</span>
                    </div>
                    <div className="mt-1.5 grid grid-cols-2 gap-2">
                      {[
                        { name: 'Identity', count: '4 docs', bg: 'bg-[#EEF4FF]', text: 'text-[#2D5FD8]', icon: <IdCard className="h-3.5 w-3.5" /> },
                        { name: 'Finance', count: '6 docs', bg: 'bg-[#ECFDF5]', text: 'text-[#10B981]', icon: <Landmark className="h-3.5 w-3.5" /> },
                        { name: 'Education', count: '3 docs', bg: 'bg-[#F5F3FF]', text: 'text-[#7C3AED]', icon: <GraduationCap className="h-3.5 w-3.5" /> },
                        { name: 'Certificates', count: '2 docs', bg: 'bg-[#F0FDFA]', text: 'text-[#0D9488]', icon: <ShieldCheck className="h-3.5 w-3.5" /> },
                      ].map((cat) => (
                        <div key={cat.name} className={`rounded-2xl p-2.5 ${cat.bg} border border-white shadow-xs`}>
                          <div className={`flex items-center justify-between ${cat.text}`}>
                            {cat.icon}
                            <span className="rounded-full bg-white/80 px-1.5 py-0.5 text-[9px] font-extrabold">
                              {cat.count}
                            </span>
                          </div>
                          <p className="mt-1.5 text-[11px] font-extrabold text-[#1B2540]">{cat.name}</p>
                        </div>
                      ))}
                    </div>
                  </div>

                  <div className="mt-3">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-1.5">
                        <p className="text-xs font-extrabold text-[#1B2540]">My Folders</p>
                        <span className="rounded-full bg-[#2D5FD8]/15 px-1.5 py-0.5 text-[9px] font-extrabold text-[#2D5FD8]">
                          3
                        </span>
                      </div>
                      <span className="rounded-full border border-[#DCE6FF] bg-white px-2 py-0.5 text-[9.5px] font-bold text-[#2D5FD8]">
                        + New Folder
                      </span>
                    </div>

                    <div className="mt-1.5 grid grid-cols-3 gap-1.5">
                      {[
                        { label: 'Dad', count: '5 docs' },
                        { label: 'Me', count: '9 docs' },
                        { label: 'Mom', count: '4 docs' },
                      ].map((f) => (
                        <div key={f.label} className="rounded-xl border border-[#E6EEFF] bg-white px-2 py-2 text-center shadow-xs">
                          <FolderOpen className="mx-auto h-3.5 w-3.5 text-[#2D5FD8]" aria-hidden="true" />
                          <p className="mt-1 text-[10px] font-extrabold text-[#1B2540]">{f.label}</p>
                          <p className="text-[8.5px] text-[#64708A]">{f.count}</p>
                        </div>
                      ))}
                    </div>
                  </div>
                </div>
              )}

              {phoneTab === 'folders' && (
                <div className="px-3.5 pb-3 pt-1">
                  <div className="flex items-center justify-between">
                    <p className="font-[var(--font-display)] text-sm font-extrabold text-[#1B2540]">
                      All Documents
                    </p>
                    <span className="rounded-full bg-[#ECFDF5] px-2 py-0.5 text-[9px] font-bold text-[#10B981]">
                      On-Device Vault
                    </span>
                  </div>
                  <div className="mt-2.5 space-y-2">
                    {[
                      { title: 'Aadhaar_Card.pdf', tag: 'Identity · PIN Locked', size: '142 KB' },
                      { title: 'Tax_Invoice_2025.pdf', tag: 'Finance · Auto-Sorted', size: '218 KB' },
                      { title: 'Driving_License.pdf', tag: 'Family · Dad', size: '186 KB' },
                      { title: 'Degree_Certificate.pdf', tag: 'Education · Verified', size: '410 KB' },
                    ].map((doc) => (
                      <div
                        key={doc.title}
                        className="flex items-center justify-between rounded-2xl border border-[#E6EEFF] bg-white px-3 py-2.5 shadow-xs"
                      >
                        <div className="flex items-center gap-2 min-w-0">
                          <FileText className="h-4 w-4 shrink-0 text-[#2D5FD8]" aria-hidden="true" />
                          <div className="min-w-0">
                            <p className="truncate text-[11px] font-extrabold text-[#1B2540]">{doc.title}</p>
                            <p className="text-[9.5px] text-[#64708A]">{doc.tag}</p>
                          </div>
                        </div>
                        <span className="shrink-0 rounded-full bg-[#EEF4FF] px-2 py-0.5 text-[9.5px] font-bold text-[#2D5FD8]">
                          {doc.size}
                        </span>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              {phoneTab === 'zenai' && (
                <div className="px-3.5 pb-3 pt-1">
                  <div className="rounded-2xl border border-[#DCE6FF] bg-white p-3 shadow-xs">
                    <div className="flex items-center justify-between border-b border-[#EEF3FF] pb-2">
                      <div className="flex items-center gap-1.5">
                        <ZenAiMark className="h-5 w-5" />
                        <span className="text-xs font-extrabold text-[#1B2540]">Zen AI</span>
                        <span className="rounded-full bg-[#ECFDF5] px-2 py-0.5 text-[9px] font-bold text-[#10B981]">
                          On-Device
                        </span>
                      </div>
                      <span className="rounded-full border border-[#DCE6FF] bg-[#F3F7FF] px-2 py-0.5 text-[9px] font-bold text-[#2D5FD8]">
                        27 credits
                      </span>
                    </div>

                    <div className="mt-2.5 space-y-2">
                      <div className="ml-auto max-w-[85%] rounded-2xl rounded-tr-sm bg-[#2D5FD8] px-3 py-2 text-[10.5px] font-semibold text-white">
                        When does my driving licence expire?
                      </div>
                      <div className="rounded-2xl rounded-tl-sm bg-[#F2F4FA] px-3 py-2 text-[10.5px] leading-snug text-[#1B2540]">
                        Your Driving Licence expires on <strong>14 Aug 2028</strong>.
                        <span className="mt-1 block font-semibold text-[#2D5FD8]">
                          Driving_License.pdf · Verified
                        </span>
                      </div>
                    </div>

                    <div className="mt-2.5 flex items-center justify-between rounded-full border border-[#DCE6FF] bg-[#F8FAFF] px-3 py-1.5 text-[10px] text-[#64708A]">
                      <span>Ask Zen AI…</span>
                      <span className="flex h-5 w-5 items-center justify-center rounded-full bg-[#2D5FD8] text-white">
                        <ArrowRight className="h-3 w-3" aria-hidden="true" />
                      </span>
                    </div>
                  </div>
                </div>
              )}

              {phoneTab === 'scanner' && (
                <div className="px-3.5 pb-3 pt-1">
                  <div className="rounded-2xl border border-[#DCE6FF] bg-white p-3 shadow-xs">
                    <div className="flex items-center justify-between">
                      <p className="text-xs font-extrabold text-[#1B2540]">Smart Document Scanner</p>
                      <span className="text-[10px] font-bold text-[#2D5FD8]">Clean Doc</span>
                    </div>
                    <div className="mt-2 flex h-32 items-center justify-center rounded-xl border border-dashed border-[#4FC3F0] bg-[#F3F7FF] p-3">
                      <div className="h-full w-24 rounded-lg border-2 border-[#2D5FD8] bg-white p-2 shadow-sm">
                        <div className="h-1.5 w-12 rounded bg-[#1B2540]/80" />
                        <div className="mt-1.5 space-y-1">
                          <div className="h-1 w-full rounded bg-[#CBD5E1]" />
                          <div className="h-1 w-5/6 rounded bg-[#CBD5E1]" />
                          <div className="h-1 w-full rounded bg-[#CBD5E1]" />
                          <div className="h-1 w-2/3 rounded bg-[#CBD5E1]" />
                        </div>
                      </div>
                    </div>
                    <div className="mt-2.5 flex gap-1.5 text-[9.5px] font-bold">
                      <span className="rounded-full bg-[#2D5FD8] px-2.5 py-1 text-white">Full Frame</span>
                      <span className="rounded-full bg-[#EEF4FF] px-2.5 py-1 text-[#2D5FD8]">A4 PDF</span>
                      <span className="rounded-full bg-[#ECFDF5] px-2.5 py-1 text-[#10B981]">50 KB Fit</span>
                    </div>
                  </div>
                </div>
              )}

              <div className="mt-1 grid grid-cols-5 items-center border-t border-[#E6EEFF] bg-white px-2 pb-2.5 pt-2 text-[9px] font-bold">
                <button
                  type="button"
                  onClick={() => setPhoneTab('home')}
                  className={`flex flex-col items-center gap-0.5 cursor-pointer ${
                    phoneTab === 'home' ? 'text-[#2D5FD8]' : 'text-[#64708A]'
                  }`}
                >
                  <Home className="h-4 w-4" aria-hidden="true" />
                  <span>Home</span>
                </button>
                <button
                  type="button"
                  onClick={() => setPhoneTab('folders')}
                  className={`flex flex-col items-center gap-0.5 cursor-pointer ${
                    phoneTab === 'folders' ? 'text-[#2D5FD8]' : 'text-[#64708A]'
                  }`}
                >
                  <FolderOpen className="h-4 w-4" aria-hidden="true" />
                  <span>Folders</span>
                </button>
                <button
                  type="button"
                  onClick={() => setPhoneTab('scanner')}
                  aria-label="Preview Smart Scanner"
                  className="mx-auto flex h-9 w-9 items-center justify-center rounded-full bg-gradient-to-br from-[#2D5FD8] to-[#4FC3F0] text-white shadow-[0_6px_14px_rgba(45,95,216,0.38)] cursor-pointer"
                >
                  <Plus className="h-4 w-4" aria-hidden="true" />
                </button>
                <button
                  type="button"
                  onClick={() => setPhoneTab('zenai')}
                  className={`flex flex-col items-center gap-0.5 cursor-pointer ${
                    phoneTab === 'zenai' ? 'text-[#2D5FD8]' : 'text-[#64708A]'
                  }`}
                >
                  <Sparkles className="h-4 w-4" aria-hidden="true" />
                  <span>Zen AI</span>
                </button>
                <button
                  type="button"
                  onClick={onOpenPlayModal}
                  className="flex flex-col items-center gap-0.5 text-[#64708A] hover:text-[#2D5FD8] cursor-pointer"
                >
                  <Settings className="h-4 w-4" aria-hidden="true" />
                  <span>Get App</span>
                </button>
              </div>
            </div>
          </div>

          <p className="mt-3 text-[11px] font-semibold text-[#5B6784]">
            Tap tabs on the phone bar above (Home, Folders, +, Zen AI) to preview screens live
          </p>

          <div className="mt-5 grid w-full max-w-md grid-cols-2 gap-2.5 lg:hidden">
            {[
              content.hero.orbitCards.topLeft,
              content.hero.orbitCards.topRight,
              'PIN + Biometric Vault',
              `${content.hero.orbitCards.bottomRightTitle}: ${content.hero.orbitCards.bottomRightBody}`,
            ].map((chip) => (
              <div
                key={chip}
                className="zenvora-glass-card px-3 py-2 text-center text-[11px] font-bold text-[#0B1B3F]"
              >
                {chip}
              </div>
            ))}
          </div>
        </div>

        <div className="mx-auto mt-10 max-w-[1200px] overflow-hidden py-2" aria-label="Supported document types">
          <div className="animate-marquee flex w-max items-center gap-3">
            {[...content.hero.marqueeChips, ...content.hero.marqueeChips].map((chip, idx) => (
              <span
                key={`${chip}-${idx}`}
                className="inline-flex items-center gap-2 rounded-full border border-[#DCE6FF] bg-white/85 px-4 py-1.5 text-xs font-semibold text-[#43506E] shadow-xs"
              >
                <span className="h-1.5 w-1.5 rounded-full bg-[#2D5FD8]" aria-hidden="true" />
                {chip}
              </span>
            ))}
          </div>
        </div>
      </div>
    </section>
  );
};
