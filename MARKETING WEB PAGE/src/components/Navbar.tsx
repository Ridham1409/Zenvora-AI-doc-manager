import React, { useEffect, useState } from 'react';
import { ArrowRight, Menu, ShieldCheck, Sparkles, X } from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { PLAY_STORE_URL } from '../data/content';
import { AppRoute } from '../utils/zenvoraLogic';
import { GooglePlayIcon, ZenvoraLogoMark } from './ZenvoraLogo';

interface NavbarProps {
  currentRoute: AppRoute;
  onNavigate: (route: AppRoute, hash?: string) => void;
  onOpenPlayModal: () => void;
}

export const Navbar: React.FC<NavbarProps> = ({
  currentRoute,
  onNavigate,
  onOpenPlayModal,
}) => {
  const { content, region } = useRegion();
  const [scrolled, setScrolled] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 20);
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  useEffect(() => {
    if (!mobileOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setMobileOpen(false);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [mobileOpen]);

  const handleLinkClick = (e: React.MouseEvent<HTMLAnchorElement>, href: string) => {
    e.preventDefault();
    setMobileOpen(false);
    onNavigate('/', href);
  };

  return (
    <>
      <header className="fixed inset-x-0 top-3 z-50 flex justify-center px-3 sm:px-4 pointer-events-none">
        <div
          className={`pointer-events-auto flex w-full items-center justify-between transition-all duration-300 ease-out ${
            scrolled
              ? 'max-w-[980px] rounded-full border border-white/80 bg-white/85 px-4 py-2 shadow-[0_16px_40px_rgba(15,23,42,0.1),0_1px_3px_rgba(0,0,0,0.05)] backdrop-blur-2xl'
              : 'max-w-[1020px] rounded-full border border-[#E2E8F0]/90 bg-white/95 px-5 py-2.5 shadow-[0_12px_32px_rgba(45,95,216,0.08)] backdrop-blur-xl'
          }`}
        >
          {/* Left: Brand Identity + On-Device Status Indicator */}
          <div className="flex shrink-0 items-center gap-2.5">
            <a
              href="#top"
              onClick={(e) => {
                e.preventDefault();
                setMobileOpen(false);
                onNavigate('/', '#top');
              }}
              className="group inline-flex items-center gap-2 rounded-full py-0.5 pr-2 focus-visible:outline-[#2D5FD8]"
              aria-label="Zenvora Home"
            >
              <div className="relative flex h-8 w-8 items-center justify-center rounded-xl bg-gradient-to-br from-white to-[#F0F5FF] shadow-xs ring-1 ring-[#DCE6FF] transition-transform duration-200 group-hover:scale-105">
                <ZenvoraLogoMark className="h-6 w-6" priority />
              </div>
              <span className="font-[var(--font-display)] text-base font-extrabold tracking-[-0.03em] text-[#0B1B3F]">
                {content.brand.name}
              </span>
            </a>

            {/* Subtle On-Device Live Status Badge */}
            <div
              className={`hidden shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full px-2.5 py-0.5 text-[10.5px] font-bold sm:inline-flex ${
                region === 'india'
                  ? 'border border-orange-200/90 bg-gradient-to-r from-orange-50/90 via-white to-emerald-50/90 text-[#C2410C] shadow-xs'
                  : 'border border-emerald-200/80 bg-emerald-50/70 text-emerald-700'
              }`}
            >
              <span className="relative flex h-1.5 w-1.5">
                <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-emerald-400 opacity-75" />
                <span className="relative inline-flex h-1.5 w-1.5 rounded-full bg-emerald-500" />
              </span>
              <span>{region === 'india' ? '🇮🇳 Made in India' : 'On-Device AI'}</span>
            </div>
          </div>

          {/* Center: Smooth Navigation Links with Hover Pill Indicator */}
          <nav aria-label="Primary navigation" className="hidden items-center gap-1 lg:flex">
            {content.nav.links.map((link) => (
              <a
                key={link.href}
                href={link.href}
                onClick={(e) => handleLinkClick(e, link.href)}
                className="rounded-full px-3 py-1.5 text-[13px] font-semibold text-[#43506E] transition-all hover:bg-[#F3F7FF] hover:text-[#2D5FD8] whitespace-nowrap"
              >
                {link.label}
              </a>
            ))}
          </nav>

          {/* Right: Play Store Pill */}
          <div className="hidden items-center gap-2.5 md:flex">
            <button
              type="button"
              onClick={onOpenPlayModal}
              data-play-url={PLAY_STORE_URL}
              className="group relative inline-flex min-h-[38px] shrink-0 whitespace-nowrap items-center gap-2 rounded-full bg-[#0B1B3F] px-4 py-1.5 text-xs font-bold text-white shadow-[0_8px_22px_rgba(11,27,63,0.25)] transition-all duration-200 hover:-translate-y-0.5 hover:bg-[#152957] hover:shadow-[0_12px_28px_rgba(45,95,216,0.35)] cursor-pointer"
            >
              <GooglePlayIcon className="h-4 w-4 shrink-0" />
              <span>{content.nav.cta}</span>
              <ArrowRight
                className="h-3.5 w-3.5 transition-transform duration-200 group-hover:translate-x-0.5 text-blue-300"
                aria-hidden="true"
              />
            </button>
          </div>

          {/* Mobile Menu Button */}
          <div className="flex items-center gap-2 md:hidden">
            <button
              type="button"
              onClick={() => setMobileOpen((prev) => !prev)}
              aria-expanded={mobileOpen}
              aria-label={mobileOpen ? 'Close navigation menu' : 'Open navigation menu'}
              className="inline-flex h-9 w-9 items-center justify-center rounded-full border border-[#DCE6FF] bg-[#F8FAFF] text-[#0B1B3F] transition-colors hover:bg-white cursor-pointer"
            >
              {mobileOpen ? <X className="h-4 w-4" /> : <Menu className="h-4 w-4" />}
            </button>
          </div>
        </div>
      </header>

      {/* Mobile Glass Drawer Overlay */}
      {mobileOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Mobile Navigation"
          className="fixed inset-0 z-50 flex items-center justify-center bg-[#0B1B3F]/40 p-4 backdrop-blur-md md:hidden"
        >
          <div className="flex h-full max-h-[620px] w-full flex-col justify-between rounded-[28px] border border-white/80 bg-white/95 p-6 shadow-[0_28px_70px_rgba(11,27,63,0.25)] backdrop-blur-2xl">
            <div className="flex items-center justify-between border-b border-[#F0F4FF] pb-4">
              <a
                href="#top"
                onClick={(e) => {
                  e.preventDefault();
                  setMobileOpen(false);
                  onNavigate('/', '#top');
                }}
                className="inline-flex items-center gap-2"
              >
                <ZenvoraLogoMark className="h-8 w-8" priority />
                <span className="font-[var(--font-display)] text-lg font-extrabold text-[#0B1B3F]">
                  Zenvora
                </span>
                <span
                  className={`ml-1 rounded-full px-2 py-0.5 text-[10px] font-bold ${
                    region === 'india'
                      ? 'border border-orange-200/90 bg-gradient-to-r from-orange-50 via-white to-emerald-50 text-[#C2410C]'
                      : 'bg-emerald-50 text-emerald-700'
                  }`}
                >
                  {region === 'india' ? '🇮🇳 Made in India' : 'On-Device'}
                </span>
              </a>
              <button
                type="button"
                onClick={() => setMobileOpen(false)}
                aria-label="Close mobile menu"
                className="inline-flex h-9 w-9 items-center justify-center rounded-full border border-[#DCE6FF] text-[#0B1B3F] cursor-pointer"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <nav className="flex flex-col gap-1.5 py-4" aria-label="Mobile primary navigation">
              {content.nav.links.map((link) => (
                <a
                  key={link.href}
                  href={link.href}
                  onClick={(e) => handleLinkClick(e, link.href)}
                  className="rounded-xl px-4 py-3 font-[var(--font-display)] text-base font-bold text-[#0B1B3F] transition-colors hover:bg-[#F3F7FF] hover:text-[#2D5FD8]"
                >
                  {link.label}
                </a>
              ))}
            </nav>

            <div className="space-y-3 border-t border-[#EEF3FF] pt-4">
              <button
                type="button"
                onClick={() => {
                  setMobileOpen(false);
                  onOpenPlayModal();
                }}
                className="group zenvora-btn-primary flex min-h-[46px] w-full items-center justify-center gap-2 px-5 py-2.5 text-xs font-bold cursor-pointer"
              >
                <GooglePlayIcon className="h-4 w-4 shrink-0" />
                <span>Get on Google Play</span>
                <ArrowRight className="h-3.5 w-3.5 transition-transform group-hover:translate-x-0.5" />
              </button>
              <p className="flex items-center justify-center gap-1.5 text-center text-xs font-medium text-[#5B6784]">
                <ShieldCheck className="h-3.5 w-3.5 text-emerald-600" />
                <span>100% On-Device · Zero Cloud Storage</span>
              </p>
            </div>
          </div>
        </div>
      )}
    </>
  );
};
