import React, { useState } from 'react';
import { ArrowRight, Check } from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { COMPANY_WEBSITE, CONTACT_EMAIL } from '../data/content';
import { AppRoute } from '../utils/zenvoraLogic';
import { MadeInIndiaBadge, XpeartzIcon, ZenvoraWordmark } from './ZenvoraLogo';

interface FooterProps {
  currentRoute: AppRoute;
  onNavigate: (route: AppRoute, hash?: string) => void;
}

export const Footer: React.FC<FooterProps> = ({ currentRoute, onNavigate }) => {
  const { content, region } = useRegion();
  const [email, setEmail] = useState('');
  const [subscribed, setSubscribed] = useState(false);

  const handleAnchor = (e: React.MouseEvent<HTMLAnchorElement>, href: string) => {
    e.preventDefault();
    if (currentRoute !== '/') {
      onNavigate('/', href);
      return;
    }
    document.querySelector(href)?.scrollIntoView({ behavior: 'smooth' });
  };

  const handleNewsletter = (e: React.FormEvent) => {
    e.preventDefault();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) return;
    setSubscribed(true);
    setEmail('');
  };

  return (
    <footer className="relative z-10 border-t border-[#CBD5E1]/80 bg-white px-4 pb-10 pt-14 shadow-[0_-16px_48px_rgba(15,23,42,0.04)] sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1160px]">
        <div className="grid grid-cols-1 gap-10 md:grid-cols-12">
          {/* Brand + Tagline */}
          <div className="md:col-span-4">
            <a
              href="#top"
              onClick={(e) => {
                e.preventDefault();
                onNavigate('/', '#top');
              }}
              aria-label="Zenvora Home"
              className="inline-flex"
            >
              <ZenvoraWordmark />
            </a>
            <p className="mt-3 max-w-xs text-sm leading-relaxed text-[#334155]">
              {content.brand.tagline}
            </p>
          </div>

          {/* Product Links */}
          <div className="md:col-span-2">
            <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#0B1B3F]">
              Product
            </h3>
            <ul className="mt-4 space-y-2.5 text-sm font-medium text-[#334155]">
              {content.footer.columns.product.map((item) => (
                <li key={item.label}>
                  <a
                    href={item.href}
                    onClick={(e) => handleAnchor(e, item.href)}
                    className="transition-colors duration-150 hover:text-[#2D5FD8]"
                  >
                    {item.label}
                  </a>
                </li>
              ))}
            </ul>
          </div>

          {/* Legal Pages */}
          <div className="md:col-span-2">
            <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#0B1B3F]">
              Legal
            </h3>
            <ul className="mt-4 space-y-2.5 text-sm font-medium text-[#334155]">
              {content.footer.columns.legal.map((item) => (
                <li key={item.route}>
                  <a
                    href={item.route}
                    onClick={(e) => {
                      e.preventDefault();
                      onNavigate(item.route);
                    }}
                    className="transition-colors duration-150 hover:text-[#2D5FD8]"
                  >
                    {item.label}
                  </a>
                </li>
              ))}
            </ul>
          </div>

          {/* Contact + Reference A Optional Newsletter Pill */}
          <div className="md:col-span-4">
            <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#0B1B3F]">
              Contact &amp; Updates
            </h3>
            <ul className="mt-4 space-y-2 text-sm text-[#334155]">
              <li>
                <a
                  href={`mailto:${CONTACT_EMAIL}`}
                  className="font-mono text-xs font-semibold text-[#2D5FD8] hover:underline"
                >
                  {CONTACT_EMAIL}
                </a>
              </li>
              <li>
                <a
                  href={COMPANY_WEBSITE}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1 font-semibold text-slate-800 transition-colors hover:text-[#2D5FD8]"
                >
                  <span>xpeartz.com</span>
                  <ArrowRight className="h-3 w-3 text-[#2D5FD8]" aria-hidden="true" />
                </a>
              </li>
            </ul>

            {/* Optional Newsletter Pill Input (Reference A style) */}
            <form onSubmit={handleNewsletter} className="mt-5">
              <label htmlFor="footer-newsletter" className="block text-xs font-bold text-[#0B1B3F]">
                {content.footer.newsletterTitle}
              </label>
              {subscribed ? (
                <div className="mt-2 inline-flex items-center gap-1.5 rounded-full bg-[#DCFCE7] px-4 py-2 text-xs font-bold text-[#16A34A]">
                  <Check className="h-3.5 w-3.5" aria-hidden="true" />
                  <span>Saved locally for launch updates.</span>
                </div>
              ) : (
                <div className="mt-2 flex items-center rounded-full border border-[#CBD5E1] bg-[#F8FAFC] p-1 shadow-sm transition-colors focus-within:border-[#2D5FD8] focus-within:bg-white focus-within:ring-2 focus-within:ring-[#2D5FD8]/20">
                  <input
                    id="footer-newsletter"
                    type="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder={content.footer.newsletterPlaceholder}
                    className="min-w-0 flex-1 bg-transparent px-3.5 py-1.5 text-xs text-[#0F172A] placeholder:text-[#64748B] focus:outline-none"
                  />
                  <button
                    type="submit"
                    className="zenvora-btn-primary inline-flex min-h-[34px] items-center gap-1 px-4 py-1.5 text-xs font-bold whitespace-nowrap cursor-pointer"
                  >
                    <span>{content.footer.newsletterButton}</span>
                    <ArrowRight className="h-3 w-3" aria-hidden="true" />
                  </button>
                </div>
              )}
            </form>
          </div>
        </div>

        <div className="mt-12 flex flex-col items-center justify-between gap-4 border-t border-[#E2E8F0] pt-6 text-xs font-medium text-[#475569] sm:flex-row">
          <div className="flex flex-wrap items-center gap-2">
            <p>{content.brand.copyright}</p>
            <span className="hidden sm:inline text-slate-300">·</span>
            <span className="text-slate-500">All rights reserved.</span>
          </div>

          <a
            href={COMPANY_WEBSITE}
            target="_blank"
            rel="noreferrer"
            className="group inline-flex items-center gap-2.5 rounded-full border border-orange-300/80 bg-gradient-to-r from-[#FFF5EC] via-white to-[#F0FDF4] px-4 py-2 text-xs font-bold text-[#C2410C] shadow-[0_2px_10px_rgba(255,103,31,0.08)] transition-all duration-200 hover:-translate-y-0.5 hover:border-orange-400 hover:shadow-md cursor-pointer"
            title="Visit Xpeartz Technologies"
          >
            <MadeInIndiaBadge className="h-4.5 w-auto" alt="Made in India Lion" />
            <span className="h-3.5 w-[1px] bg-orange-200" aria-hidden="true" />
            <XpeartzIcon className="h-4 w-4 shrink-0 rounded-xs" alt="Xpeartz" />
            <span className="text-slate-800">
              Made in Bharat by <strong className="font-black text-[#0B1B3F] group-hover:text-[#2D5FD8] transition-colors">Xpeartz Technologies</strong>
            </span>
            <ArrowRight className="h-3.5 w-3.5 text-[#2D5FD8] transition-transform duration-200 group-hover:translate-x-0.5" aria-hidden="true" />
          </a>
        </div>
      </div>
    </footer>
  );
};
